package org.ntqqrev.acidify.internal.context

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.crypto.hash.SHA1Stream
import org.ntqqrev.acidify.internal.proto.message.media.SliceUploadBody
import org.ntqqrev.acidify.internal.proto.message.media.SliceUploadReq
import org.ntqqrev.acidify.internal.proto.message.media.SliceUploadResp
import org.ntqqrev.acidify.internal.proto.message.media.SliceUploadSha1State
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.internal.util.sha1
import org.ntqqrev.acidify.logging.Logger
import org.ntqqrev.acidify.spi.AsyncMediaReader
import org.ntqqrev.acidify.spi.MediaSource
import org.ntqqrev.acidify.spi.readFully
import org.ntqqrev.acidify.spi.use
import kotlin.time.Duration.Companion.milliseconds

/**
 * NTQQ multimedia `/sliceupload` uploader (`common/quic_transfer/upload` over HTTPS).
 *
 * Implements the official 3-phase slicing state machine verified from `QuicUploaderOpti`:
 * 1. **Phase 1 (Slice 0 exclusive init)**: sends slice 0 alone with `withInitInfo = true`
 *    (carrying `CumulateSha1` / `extType` / `extBuf`), then applies any server-rotated `uKey`
 *    and 128KB/bit `sliceBitmap` before enabling parallelism.
 * 2. **Phase 2 (Middle slices `1 .. N-2` parallel)**: uploads remaining middle slices with
 *    bounded concurrency (`Semaphore`), `withInitInfo = false`, skipping slices already marked
 *    complete in `sliceBitmap`, and retrying transient slice failures with `X-Retried-Times`.
 * 3. **Phase 3 (Last slice `N-1` exclusive barrier)**: waits until all earlier slices `0 .. N-2`
 *    have completed, then sends the final slice alone (`withInitInfo = false`) so the server
 *    can finalize and verify the assembled file.
 */
internal class SliceUploadContext(
    private val client: AcidifyClient<*>,
) {
    private val logger: Logger = client.createLogger("SliceUploadContext")

    companion object {
        const val BITMAP_UNIT_BYTES = 128 * 1024 // 128KB per bit in sliceBitmap
        const val CHUNK_SIZE = 1024 * 1024 // 1MB (8 bits per slice)
        const val DEFAULT_CONCURRENCY = 4
        const val MAX_CONCURRENCY = 5
        const val DEFAULT_MAX_SLICE_RETRIES = 3
        const val DEFAULT_UPLOAD_TIMEOUT_MS = 1200_000L // 1200 seconds
        const val DEFAULT_CHUNK_TIMEOUT_MS = 60_000L // 60 seconds
        private const val INITIAL_RETRY_BACKOFF_MS = 500L
        private const val MAX_RETRY_BACKOFF_MS = 10_000L
        private const val SKIP_BUFFER_SIZE = 64 * 1024
        private const val UPLOAD_URL = "https://multimedia.qfile.qq.com/sliceupload"
        private const val USER_AGENT = "Mozilla/5.0 (compatible; MSIE 10.0; Windows NT 6.2)"
    }

    internal class SliceHttpResponse(
        val statusCode: Int,
        val statusDesc: String,
        val body: ByteArray,
    )

    internal class ParsedSliceOutcome(
        val newUkey: String? = null,
        val sliceBitmap: ByteArray = byteArrayOf(),
    )

    private class SliceFailureException(
        message: String,
        val retryable: Boolean,
        val retryGapMs: Long = 0L,
        cause: Throwable? = null,
    ) : IllegalStateException(message, cause)

    internal suspend fun uploadFile(
        uKey: String,
        appId: Int,
        source: MediaSource,
        size: Long,
        fileUuid: ByteArray = byteArrayOf(),
        extType: Int = 0,
        extBuf: ByteArray = byteArrayOf(),
        concurrency: Int = DEFAULT_CONCURRENCY,
        maxSliceRetries: Int = DEFAULT_MAX_SLICE_RETRIES,
        timeout: Long = DEFAULT_UPLOAD_TIMEOUT_MS,
        chunkTimeout: Long = DEFAULT_CHUNK_TIMEOUT_MS,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        uploadFileWithTransport(
            uKey = uKey,
            appId = appId,
            source = source,
            size = size,
            fileUuid = fileUuid,
            extType = extType,
            extBuf = extBuf,
            sliceSize = CHUNK_SIZE,
            concurrency = concurrency,
            maxSliceRetries = maxSliceRetries,
            timeout = timeout,
            chunkTimeout = chunkTimeout,
            onProgress = onProgress,
            transport = ::postSliceHttp,
        )
    }

    internal suspend fun uploadFileWithTransport(
        uKey: String,
        appId: Int,
        source: MediaSource,
        size: Long,
        fileUuid: ByteArray = byteArrayOf(),
        extType: Int = 0,
        extBuf: ByteArray = byteArrayOf(),
        sliceSize: Int = CHUNK_SIZE,
        concurrency: Int = DEFAULT_CONCURRENCY,
        maxSliceRetries: Int = DEFAULT_MAX_SLICE_RETRIES,
        timeout: Long = DEFAULT_UPLOAD_TIMEOUT_MS,
        chunkTimeout: Long = DEFAULT_CHUNK_TIMEOUT_MS,
        onProgress: ((Long, Long) -> Unit)? = null,
        transport: suspend (payload: ByteArray, retryAttempt: Int, chunkTimeoutMs: Long) -> SliceHttpResponse,
    ) {
        require(size > 0L) { "SliceUpload size must be positive: $size" }
        require(sliceSize > 0 && sliceSize % BITMAP_UNIT_BYTES == 0) {
            "SliceUpload sliceSize must be a positive multiple of ${BITMAP_UNIT_BYTES}: $sliceSize"
        }

        val resolvedConcurrency = concurrency.coerceIn(1, MAX_CONCURRENCY)
        val resolvedMaxRetries = maxSliceRetries.coerceAtLeast(0)
        val chunkCount = ((size + sliceSize - 1L) / sliceSize).toInt()

        // Pass 1: compute cumulative SHA1 states for all chunks and retain slice 0 bytes
        // so Phase 1 can run immediately without reopening the source for single-slice files.
        val sha1Stream = SHA1Stream()
        lateinit var firstSliceData: ByteArray
        val sha1StateList = source.openAsyncReader().use { scanReader ->
            List(chunkCount) { i ->
                val chunkOffset = i.toLong() * sliceSize
                val chunkLen = minOf(sliceSize.toLong(), size - chunkOffset).toInt()
                val chunkBuffer = ByteArray(chunkLen)
                scanReader.readFully(chunkBuffer)
                if (i == 0) {
                    firstSliceData = chunkBuffer
                }
                sha1Stream.update(chunkBuffer)
                ByteArray(SHA1Stream.Sha1DigestSize).also { digest ->
                    if (i != chunkCount - 1) {
                        sha1Stream.hash(digest, false)
                    } else {
                        sha1Stream.final(digest)
                    }
                }
            }
        }

        val stateMutex = Mutex()
        var currentUKey = uKey
        val completedSlices = BooleanArray(chunkCount)
        var completedBytes = 0L

        fun sliceLengthOf(index: Int): Int {
            val offset = index.toLong() * sliceSize
            return minOf(sliceSize.toLong(), size - offset).toInt()
        }

        suspend fun markSliceDoneAndApplyOutcome(sliceIndex: Int, outcome: ParsedSliceOutcome) {
            val progressSnapshot = stateMutex.withLock {
                if (!completedSlices[sliceIndex]) {
                    completedSlices[sliceIndex] = true
                    completedBytes += sliceLengthOf(sliceIndex).toLong()
                }
                if (outcome.newUkey != null && outcome.newUkey != currentUKey) {
                    logger.d { "SliceUpload uKey refreshed by server after slice $sliceIndex" }
                    currentUKey = outcome.newUkey
                }
                if (outcome.sliceBitmap.isNotEmpty()) {
                    val bitmapHits = applySliceBitmap(
                        bitmap = outcome.sliceBitmap,
                        sliceSize = sliceSize,
                        completedSlices = completedSlices,
                    )
                    if (bitmapHits.isNotEmpty()) {
                        for (hitIdx in bitmapHits) {
                            completedBytes += sliceLengthOf(hitIdx).toLong()
                        }
                        logger.d {
                            "SliceUpload bitmap marked ${bitmapHits.size} additional slice(s) complete: $bitmapHits"
                        }
                    }
                }
                completedBytes.coerceAtMost(size)
            }
            val pct = progressSnapshot * 100L / size
            logger.v { "SliceUpload progress: $pct% ($progressSnapshot/$size)" }
            onProgress?.invoke(progressSnapshot, size)
        }

        suspend fun uploadSliceWithRetry(
            sliceIndex: Int,
            sliceData: ByteArray,
            withInitInfo: Boolean,
        ) {
            val start = sliceIndex.toLong() * sliceSize
            val end = start + sliceData.size.toLong() - 1L
            val sliceSha1 = sliceData.sha1()

            var attempt = 0
            while (true) {
                val activeUKey = stateMutex.withLock { currentUKey }
                val req = SliceUploadReq(
                    cmd = 0,
                    appId = appId,
                    clientType = 2L,
                    body = SliceUploadBody(
                        fileUuid = fileUuid,
                        uKey = activeUKey,
                        start = start,
                        end = end,
                        sha1 = sliceSha1,
                        sha1StateV = if (withInitInfo) SliceUploadSha1State(state = sha1StateList) else null,
                        body = sliceData,
                        extType = if (withInitInfo) extType else 0,
                        extBuf = if (withInitInfo) extBuf else byteArrayOf(),
                    ),
                )
                val payload = req.pbEncode()

                try {
                    val httpResp = try {
                        transport(payload, attempt, chunkTimeout)
                    } catch (e: TimeoutCancellationException) {
                        throw SliceFailureException(
                            message = "SliceUpload slice $sliceIndex [$start..$end] timed out (${chunkTimeout / 1000}s)",
                            retryable = true,
                            cause = e,
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        throw SliceFailureException(
                            message = "SliceUpload slice $sliceIndex [$start..$end] request failed: ${e.message}",
                            retryable = true,
                            cause = e,
                        )
                    }

                    val outcome = parseChunkResponse(
                        statusCode = httpResp.statusCode,
                        statusDesc = httpResp.statusDesc,
                        responseBytes = httpResp.body,
                        start = start,
                        end = end,
                    )
                    markSliceDoneAndApplyOutcome(sliceIndex, outcome)
                    return
                } catch (e: SliceFailureException) {
                    currentCoroutineContext().ensureActive()
                    if (!e.retryable || attempt >= resolvedMaxRetries) {
                        logger.e(e) {
                            "SliceUpload slice $sliceIndex [$start..$end] failed permanently " +
                                "(attempt=$attempt/$resolvedMaxRetries, retryable=${e.retryable}): ${e.message}"
                        }
                        throw e
                    }
                    val backoffMs = computeRetryDelayMs(attempt, e.retryGapMs)
                    attempt += 1
                    logger.w {
                        "SliceUpload slice $sliceIndex [$start..$end] failed (attempt $attempt/$resolvedMaxRetries), " +
                            "retrying in ${backoffMs}ms: ${e.message}"
                    }
                    delay(backoffMs)
                }
            }
        }

        try {
            withTimeout(timeout.milliseconds) {
                // Phase 1: Upload slice 0 exclusively with init info (CumulateSha1 / ext).
                uploadSliceWithRetry(
                    sliceIndex = 0,
                    sliceData = firstSliceData,
                    withInitInfo = true,
                )

                if (chunkCount == 1) {
                    return@withTimeout
                }

                val allDoneAfterFirst = stateMutex.withLock { completedSlices.all { it } }
                if (allDoneAfterFirst) {
                    logger.d { "SliceUpload all $chunkCount slices already complete after slice 0 bitmap" }
                    return@withTimeout
                }

                // Pass 2: stream remaining slices 1 .. N-1.
                source.openAsyncReader().use { uploadReader ->
                    val discardBuffer = ByteArray(SKIP_BUFFER_SIZE)
                    uploadReader.skipFully(firstSliceData.size.toLong(), discardBuffer)

                    // Phase 2: Upload middle slices 1 .. N-2 with bounded concurrency.
                    // Acquire a semaphore permit BEFORE reading each chunk from uploadReader
                    // so in-memory buffered slices never exceed `resolvedConcurrency`.
                    val lastIndex = chunkCount - 1
                    if (lastIndex > 1) {
                        val semaphore = Semaphore(resolvedConcurrency)
                        coroutineScope {
                            for (sliceIndex in 1 until lastIndex) {
                                val chunkLen = sliceLengthOf(sliceIndex)
                                val alreadyDone = stateMutex.withLock { completedSlices[sliceIndex] }
                                if (alreadyDone) {
                                    uploadReader.skipFully(chunkLen.toLong(), discardBuffer)
                                    continue
                                }

                                semaphore.acquire()
                                val chunkBuffer = try {
                                    // Re-check after acquiring permit in case an in-flight slice updated sliceBitmap.
                                    val doneAfterWait = stateMutex.withLock { completedSlices[sliceIndex] }
                                    if (doneAfterWait) {
                                        uploadReader.skipFully(chunkLen.toLong(), discardBuffer)
                                        semaphore.release()
                                        continue
                                    }
                                    ByteArray(chunkLen).also { uploadReader.readFully(it) }
                                } catch (e: Throwable) {
                                    semaphore.release()
                                    throw e
                                }

                                launch {
                                    try {
                                        uploadSliceWithRetry(
                                            sliceIndex = sliceIndex,
                                            sliceData = chunkBuffer,
                                            withInitInfo = false,
                                        )
                                    } finally {
                                        semaphore.release()
                                    }
                                }
                            }
                        }
                    }

                    // Phase 3: Barrier passed — all slices 0 .. N-2 are complete.
                    // Upload final slice N-1 exclusively so the server can safely finalize the file.
                    val lastAlreadyDone = stateMutex.withLock { completedSlices[lastIndex] }
                    if (!lastAlreadyDone) {
                        val lastChunkLen = sliceLengthOf(lastIndex)
                        val lastBuffer = ByteArray(lastChunkLen)
                        uploadReader.readFully(lastBuffer)
                        uploadSliceWithRetry(
                            sliceIndex = lastIndex,
                            sliceData = lastBuffer,
                            withInitInfo = false,
                        )
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("SliceUpload timed out (${timeout / 1000}s)", e)
        }
    }

    private suspend fun postSliceHttp(
        payload: ByteArray,
        retryAttempt: Int,
        chunkTimeoutMs: Long,
    ): SliceHttpResponse = withTimeout(chunkTimeoutMs.milliseconds) {
        val response = client.httpClient.post(UPLOAD_URL) {
            headers {
                append(HttpHeaders.Accept, "*/*")
                append(HttpHeaders.UserAgent, USER_AGENT)
                append(HttpHeaders.Connection, "Keep-Alive")
                append(HttpHeaders.AcceptEncoding, "gzip")
                append("X-Retried-Times", retryAttempt.toString())
            }
            setBody(payload)
        }
        SliceHttpResponse(
            statusCode = response.status.value,
            statusDesc = response.status.description,
            body = response.readRawBytes(),
        )
    }

    internal fun parseChunkResponse(
        statusCode: Int,
        statusDesc: String,
        responseBytes: ByteArray,
        start: Long,
        end: Long,
    ): ParsedSliceOutcome {
        when (statusCode) {
            HttpStatusCode.NoContent.value,
            HttpStatusCode.ResetContent.value,
            -> {
                logger.v { "SliceUpload chunk [$start..$end] completed with HTTP $statusCode" }
                return ParsedSliceOutcome()
            }

            HttpStatusCode.NotModified.value -> {
                logger.v { "SliceUpload chunk [$start..$end] already present on server (HTTP 304)" }
                return ParsedSliceOutcome()
            }

            HttpStatusCode.OK.value,
            HttpStatusCode.PartialContent.value,
            -> {
                if (responseBytes.isEmpty()) {
                    if (statusCode == HttpStatusCode.PartialContent.value) {
                        logger.v { "SliceUpload chunk [$start..$end] resume ack (HTTP 206, empty body)" }
                        return ParsedSliceOutcome()
                    }
                    logger.e { "SliceUpload chunk [$start..$end] returned HTTP 200 with empty body" }
                    throw SliceFailureException(
                        message = "SliceUpload chunk [$start..$end] returned empty HTTP 200 body",
                        retryable = true,
                    )
                }

                val resp = try {
                    responseBytes.pbDecode<SliceUploadResp>()
                } catch (e: Exception) {
                    logger.e(e) {
                        "SliceUpload chunk [$start..$end] failed to decode response (HTTP $statusCode): ${responseBytes.toHexString()}"
                    }
                    throw SliceFailureException(
                        message = "SliceUpload chunk [$start..$end] failed to decode response (HTTP $statusCode)",
                        retryable = true,
                        cause = e,
                    )
                }

                if (resp.retCode != 0) {
                    val allowRetry = resp.isRetryable && resp.retryType != 0
                    logger.e {
                        "SliceUpload chunk [$start..$end] server error: retCode=${resp.retCode}, " +
                            "retMsg=${resp.retMsg}, retryable=${resp.isRetryable}, " +
                            "retryType=${resp.retryType}, retryGapMs=${resp.retryGapMs}"
                    }
                    throw SliceFailureException(
                        message = "SliceUpload chunk [$start..$end] failed: retCode=${resp.retCode}, " +
                            "retMsg=${resp.retMsg}, retryable=${resp.isRetryable}, retryType=${resp.retryType}",
                        retryable = allowRetry,
                        retryGapMs = resp.retryGapMs,
                    )
                }

                val rotatedUkey = if (resp.body.isUkeyChanged && resp.body.newUkey.isNotEmpty()) {
                    resp.body.newUkey
                } else {
                    null
                }
                return ParsedSliceOutcome(
                    newUkey = rotatedUkey,
                    sliceBitmap = resp.body.sliceBitmap,
                )
            }

            else -> {
                val decoded = if (responseBytes.isNotEmpty()) {
                    runCatching { responseBytes.pbDecode<SliceUploadResp>() }.getOrNull()
                } else {
                    null
                }
                val isTransientHttp = statusCode >= 500 || statusCode == 408 || statusCode == 429
                val allowRetry = when {
                    decoded != null && decoded.retCode != 0 -> decoded.isRetryable && decoded.retryType != 0
                    else -> isTransientHttp
                }
                val detail = if (decoded != null && (decoded.retCode != 0 || decoded.retMsg.isNotEmpty())) {
                    "retCode=${decoded.retCode}, retMsg=${decoded.retMsg}, retryable=${decoded.isRetryable}"
                } else {
                    "body=${responseBytes.toHexString()}"
                }
                logger.e { "SliceUpload chunk [$start..$end] failed: HTTP $statusCode $statusDesc ($detail)" }
                throw SliceFailureException(
                    message = "SliceUpload chunk [$start..$end] failed: HTTP $statusCode $statusDesc ($detail)",
                    retryable = allowRetry,
                    retryGapMs = decoded?.retryGapMs ?: 0L,
                )
            }
        }
    }

    /**
     * Parses NTQQ's 128KB/bit MSB-first `sliceBitmap` (`SliceUploadRespBody.sliceBitmap`),
     * marks newly completed slices in [completedSlices], and returns their indices.
     */
    internal fun applySliceBitmap(
        bitmap: ByteArray,
        sliceSize: Int,
        completedSlices: BooleanArray,
    ): List<Int> {
        if (bitmap.isEmpty() || sliceSize <= 0 || sliceSize % BITMAP_UNIT_BYTES != 0) {
            return emptyList()
        }
        val bitsPerSlice = sliceSize / BITMAP_UNIT_BYTES
        val totalBits = bitmap.size * 8
        val maxMappedSlices = minOf(completedSlices.size, totalBits / bitsPerSlice)
        val newlyCompleted = mutableListOf<Int>()

        for (sliceIdx in 0 until maxMappedSlices) {
            if (completedSlices[sliceIdx]) continue
            val bitStart = sliceIdx * bitsPerSlice
            var allBitsSet = true
            for (bitOffset in 0 until bitsPerSlice) {
                val globalBit = bitStart + bitOffset
                val byteVal = bitmap[globalBit ushr 3].toInt() and 0xFF
                val bitMask = 1 shl (7 - (globalBit and 7))
                if ((byteVal and bitMask) == 0) {
                    allBitsSet = false
                    break
                }
            }
            if (allBitsSet) {
                completedSlices[sliceIdx] = true
                newlyCompleted += sliceIdx
            }
        }
        return newlyCompleted
    }

    private val SliceUploadResp.isRetryable: Boolean
        get() = retryable != 0L

    private fun computeRetryDelayMs(attempt: Int, serverRetryGapMs: Long): Long {
        if (serverRetryGapMs > 0L) {
            return serverRetryGapMs.coerceAtMost(MAX_RETRY_BACKOFF_MS)
        }
        val shift = attempt.coerceAtMost(4)
        return (INITIAL_RETRY_BACKOFF_MS shl shift).coerceAtMost(MAX_RETRY_BACKOFF_MS)
    }

    private suspend fun AsyncMediaReader.skipFully(bytesToSkip: Long, discardBuffer: ByteArray) {
        var remaining = bytesToSkip
        while (remaining > 0L) {
            val step = minOf(remaining, discardBuffer.size.toLong()).toInt()
            readFully(discardBuffer, 0, step)
            remaining -= step.toLong()
        }
    }
}
