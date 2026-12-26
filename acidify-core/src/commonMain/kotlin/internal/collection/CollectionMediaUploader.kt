package org.ntqqrev.acidify.internal.collection

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.http.content.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.api.toLowerHex
import org.ntqqrev.acidify.exception.ServiceException
import org.ntqqrev.acidify.exception.WebApiException
import org.ntqqrev.acidify.internal.context.WeiyunCollectorTransport
import org.ntqqrev.acidify.internal.proto.collection.UploadFileInfoPb
import org.ntqqrev.acidify.internal.util.readUInt32BE
import org.ntqqrev.acidify.spi.AsyncMediaReader
import org.ntqqrev.acidify.spi.MediaSource
import org.ntqqrev.acidify.spi.readFully
import kotlin.time.Duration.Companion.milliseconds

/**
 * Binary chunked HTTP uploader for QQ Collection media (`CollectionUploadWorker` + `weiyun::EncodeUploadReq`).
 *
 * - Picture uploads (`cmd = 10000`) post to `https://pic.pieceup.qq.com/` authenticated with `vt = 8` (A2 hex).
 * - File / video uploads (`cmd = 1007`) post to `{https|http}://{host}:{port}/ftn_handler` authenticated with
 *   `vt = 27` (`weiyun.com` `p_skey`).
 */
internal object CollectionMediaUploader {
    internal const val MAGIC: Int = 0xABCD9876.toInt()
    internal const val CMD_UPLOAD_PIC: Int = 10000
    internal const val CMD_UPLOAD_FILE: Int = 1007
    internal const val CHUNK_SIZE: Int = 128 * 1024 // 0x20000
    internal const val COMMON_HEADER_SIZE: Int = 16
    internal const val MIN_RESPONSE_SIZE: Int = 21

    internal const val PIC_UPLOAD_HOST: String = "pic.pieceup.qq.com"
    internal const val PIC_UPLOAD_URL: String = "https://pic.pieceup.qq.com/"
    internal const val LOGIN_TYPE_A2: Int = 8

    internal const val RET_OFFSET_RESYNC: Int = 200005 // 0x30d45
    internal const val RET_RESET_UPLOAD: Int = 190012 // 0x2e63c

    private const val MAX_RESYNC_RETRIES: Int = 3
    private const val MAX_RESET_RETRIES: Int = 3
    private const val MAX_STAGNANT_RETRIES: Int = 3
    private const val MAX_HTTP_RETRIES: Int = 3
    private const val SKIP_BUFFER_SIZE: Int = 64 * 1024

    internal data class UploadChunkResponse(
        val retCode: Int,
        val flag: Int,
        val nextOffset: Long,
    )

    /**
     * Serializes a Weiyun collection upload request frame (`EncodeUploadReq`, all big-endian).
     *
     * `cmd == 10000` (picture) omits the 8-byte 64-bit high-word pair (`fileSizeHigh`, `offsetHigh`),
     * while `cmd == 1007` (file/video) includes them immediately before the chunk payload.
     */
    internal fun packUploadFrame(
        cmd: Int,
        checkKey: ByteArray,
        sha1: ByteArray,
        fileSize: Long,
        offset: Long,
        chunk: ByteArray,
        chunkLength: Int = chunk.size,
    ): ByteArray {
        require(checkKey.size <= 0xFFFF) { "checkKey too large: ${checkKey.size}" }
        require(sha1.size <= 0xFFFF) { "sha1 too large: ${sha1.size}" }
        require(chunkLength in 0..chunk.size) {
            "Invalid chunkLength=$chunkLength for buffer size=${chunk.size}"
        }

        val includeHighWords = cmd == CMD_UPLOAD_FILE
        val metaSize = if (includeHighWords) 20 else 12
        val bodyLen = 2 + checkKey.size + 2 + sha1.size + metaSize + chunkLength
        val out = ByteArray(COMMON_HEADER_SIZE + bodyLen)
        var pos = 0

        // 16-byte common header (big-endian)
        pos = writeInt32BE(out, pos, MAGIC)
        pos = writeInt32BE(out, pos, cmd)
        pos = writeInt32BE(out, pos, 0)
        pos = writeInt32BE(out, pos, bodyLen)

        // Body header (big-endian)
        pos = writeUInt16BE(out, pos, checkKey.size)
        if (checkKey.isNotEmpty()) {
            checkKey.copyInto(out, pos)
            pos += checkKey.size
        }

        pos = writeUInt16BE(out, pos, sha1.size)
        if (sha1.isNotEmpty()) {
            sha1.copyInto(out, pos)
            pos += sha1.size
        }

        pos = writeInt32BE(out, pos, (fileSize and 0xFFFFFFFFL).toInt())
        pos = writeInt32BE(out, pos, (offset and 0xFFFFFFFFL).toInt())
        pos = writeInt32BE(out, pos, chunkLength)
        if (includeHighWords) {
            pos = writeInt32BE(out, pos, (fileSize ushr 32).toInt())
            pos = writeInt32BE(out, pos, (offset ushr 32).toInt())
        }

        if (chunkLength > 0) {
            chunk.copyInto(out, pos, 0, chunkLength)
        }
        return out
    }

    /**
     * Parses a Weiyun collection upload response frame (`ParseResponseBuffer`, `>= 21` bytes, big-endian).
     */
    internal fun parseUploadResponse(bytes: ByteArray): UploadChunkResponse {
        require(bytes.size >= MIN_RESPONSE_SIZE) {
            "Collection upload response too short: ${bytes.size} bytes (expected >= $MIN_RESPONSE_SIZE)"
        }
        val magic = bytes.readUInt32BE(0).toInt()
        require(magic == MAGIC) {
            "Invalid collection upload response magic: 0x${magic.toUInt().toString(16)}"
        }
        val retCode = bytes.readUInt32BE(4).toInt()
        val flag = bytes[COMMON_HEADER_SIZE].toInt() and 0xFF
        val nextOffset = bytes.readUInt32BE(COMMON_HEADER_SIZE + 1)
        return UploadChunkResponse(
            retCode = retCode,
            flag = flag,
            nextOffset = nextOffset,
        )
    }

    internal suspend fun uploadPic(
        client: AcidifyClient<*>,
        source: MediaSource,
        sha1: ByteArray,
        picId: String,
    ) {
        val a2 = client.session.a2
        check(a2.isNotEmpty()) { "Session A2 ticket is empty; cannot upload collection picture" }
        val uin = client.uin
        val cookie =
            "uin=$uin;vt=$LOGIN_TYPE_A2;vi=${a2.toLowerHex()};pid=$picId;appid=${WeiyunCollectorTransport.WEIYUN_APP_ID}"
        uploadChunks(
            client = client,
            url = PIC_UPLOAD_URL,
            host = PIC_UPLOAD_HOST,
            cookie = cookie,
            cmd = CMD_UPLOAD_PIC,
            checkKey = byteArrayOf(),
            sha1 = sha1,
            source = source,
        )
    }

    internal suspend fun uploadFile(
        client: AcidifyClient<*>,
        source: MediaSource,
        sha1: ByteArray,
        fid: String,
        uploadInfo: UploadFileInfoPb,
    ) {
        val isHttps = uploadInfo.httpsHost.isNotEmpty()
        val host = if (isHttps) uploadInfo.httpsHost else uploadInfo.httpHost
        val port = if (isHttps) uploadInfo.httpsPort else uploadInfo.httpPort
        check(host.isNotEmpty()) { "Missing upload host in FastUploadResource response for fid=$fid" }
        val scheme = if (isHttps) "https" else "http"
        val authority = if (port > 0) "$host:$port" else host
        val url = "$scheme://$authority/ftn_handler"

        val uin = client.uin
        val psKey = client.ticket.getPSKey(WeiyunCollectorTransport.WEIYUN_DOMAIN)
        val cookie =
            "uin=$uin;vt=${WeiyunCollectorTransport.LOGIN_TYPE_PSKEY};vi=$psKey;pid=$fid;appid=${WeiyunCollectorTransport.WEIYUN_APP_ID}"
        uploadChunks(
            client = client,
            url = url,
            host = host,
            cookie = cookie,
            cmd = CMD_UPLOAD_FILE,
            checkKey = uploadInfo.checkKey,
            sha1 = sha1,
            source = source,
        )
    }

    private suspend fun uploadChunks(
        client: AcidifyClient<*>,
        url: String,
        host: String,
        cookie: String,
        cmd: Int,
        checkKey: ByteArray,
        sha1: ByteArray,
        source: MediaSource,
    ) {
        val fileSize = source.size
        require(fileSize >= 0L) { "MediaSource size cannot be negative: $fileSize" }

        var offset = 0L
        var reader: AsyncMediaReader? = null
        var readerOffset = 0L
        var resyncRetries = 0
        var resetRetries = 0
        var stagnantRetries = 0

        try {
            while (true) {
                val chunkLen = if (fileSize == 0L) {
                    0
                } else {
                    minOf(CHUNK_SIZE.toLong(), fileSize - offset).toInt()
                }

                val chunkBytes = if (chunkLen == 0) {
                    ByteArray(0)
                } else {
                    if (reader == null || readerOffset > offset) {
                        reader?.close()
                        reader = source.openAsyncReader()
                        readerOffset = 0L
                    }
                    if (readerOffset < offset) {
                        skipBytes(reader, offset - readerOffset)
                        readerOffset = offset
                    }
                    ByteArray(chunkLen).also { buf ->
                        reader.readFully(buf, 0, chunkLen)
                        readerOffset += chunkLen
                    }
                }

                val frame = packUploadFrame(
                    cmd = cmd,
                    checkKey = checkKey,
                    sha1 = sha1,
                    fileSize = fileSize,
                    offset = offset,
                    chunk = chunkBytes,
                )

                val rsp = postChunkWithRetry(
                    client = client,
                    url = url,
                    host = host,
                    cookie = cookie,
                    cmd = cmd,
                    frame = frame,
                )

                when (rsp.retCode) {
                    0 -> {
                        if (rsp.flag == 1) {
                            break
                        }
                        if (rsp.nextOffset <= offset) {
                            stagnantRetries++
                            if (stagnantRetries >= MAX_STAGNANT_RETRIES) {
                                throw ServiceException(
                                    cmd = "weiyun.collection.upload.$cmd",
                                    retCode = rsp.retCode,
                                    extra = "Upload offset did not advance (cur=$offset, next=${rsp.nextOffset})",
                                )
                            }
                        } else {
                            stagnantRetries = 0
                            offset = rsp.nextOffset
                        }
                    }

                    RET_OFFSET_RESYNC -> {
                        resyncRetries++
                        if (resyncRetries > MAX_RESYNC_RETRIES) {
                            throw ServiceException(
                                cmd = "weiyun.collection.upload.$cmd",
                                retCode = rsp.retCode,
                                extra = "Collection upload offset resync exceeded retry limit at offset=$offset",
                            )
                        }
                        if (rsp.flag == 1) {
                            break
                        }
                        if (rsp.nextOffset <= offset) {
                            stagnantRetries++
                            if (stagnantRetries >= MAX_STAGNANT_RETRIES) {
                                throw ServiceException(
                                    cmd = "weiyun.collection.upload.$cmd",
                                    retCode = rsp.retCode,
                                    extra = "Collection upload resync offset did not advance (cur=$offset, next=${rsp.nextOffset})",
                                )
                            }
                        } else {
                            stagnantRetries = 0
                            offset = rsp.nextOffset
                        }
                    }

                    RET_RESET_UPLOAD -> {
                        resetRetries++
                        if (resetRetries > MAX_RESET_RETRIES) {
                            throw ServiceException(
                                cmd = "weiyun.collection.upload.$cmd",
                                retCode = rsp.retCode,
                                extra = "Collection upload reset exceeded retry limit at offset=$offset",
                            )
                        }
                        stagnantRetries = 0
                        offset = 0L
                    }

                    else -> {
                        throw ServiceException(
                            cmd = "weiyun.collection.upload.$cmd",
                            retCode = rsp.retCode,
                            extra = "Collection upload rejected chunk at offset=$offset with retCode=${rsp.retCode}",
                        )
                    }
                }

                if (offset >= fileSize && fileSize > 0L) {
                    stagnantRetries++
                    if (stagnantRetries >= MAX_STAGNANT_RETRIES) {
                        break
                    }
                }
            }
        } finally {
            withContext(NonCancellable) {
                reader?.close()
            }
        }
    }

    private suspend fun postChunkWithRetry(
        client: AcidifyClient<*>,
        url: String,
        host: String,
        cookie: String,
        cmd: Int,
        frame: ByteArray,
    ): UploadChunkResponse {
        var lastError: Throwable? = null
        for (attempt in 0 until MAX_HTTP_RETRIES) {
            try {
                val httpResp = client.httpClient.post(url) {
                    header(HttpHeaders.Cookie, cookie)
                    header(HttpHeaders.Host, host)
                    header(HttpHeaders.Range, "bytes=0-")
                    setBody(ByteArrayContent(frame, ContentType.Application.OctetStream))
                }
                if (!httpResp.status.isSuccess()) {
                    throw WebApiException(
                        "Weiyun collection upload HTTP request failed for cmd $cmd at $url",
                        httpResp.status.value,
                    )
                }
                return parseUploadResponse(httpResp.readRawBytes())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                lastError = e
                if (attempt + 1 < MAX_HTTP_RETRIES) {
                    delay((500L shl attempt.coerceAtMost(2)).milliseconds)
                }
            }
        }
        throw lastError ?: IllegalStateException("Collection upload failed for cmd $cmd at $url")
    }

    private suspend fun skipBytes(reader: AsyncMediaReader, count: Long) {
        var remaining = count
        val scratch = ByteArray(minOf(remaining, SKIP_BUFFER_SIZE.toLong()).toInt())
        while (remaining > 0L) {
            val toRead = minOf(remaining, scratch.size.toLong()).toInt()
            reader.readFully(scratch, 0, toRead)
            remaining -= toRead
        }
    }

    private fun writeUInt16BE(out: ByteArray, pos: Int, value: Int): Int {
        out[pos] = ((value ushr 8) and 0xFF).toByte()
        out[pos + 1] = (value and 0xFF).toByte()
        return pos + 2
    }

    private fun writeInt32BE(out: ByteArray, pos: Int, value: Int): Int {
        out[pos] = ((value ushr 24) and 0xFF).toByte()
        out[pos + 1] = ((value ushr 16) and 0xFF).toByte()
        out[pos + 2] = ((value ushr 8) and 0xFF).toByte()
        out[pos + 3] = (value and 0xFF).toByte()
        return pos + 4
    }
}
