package org.ntqqrev.acidify.internal.dataline

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.service.file.ApplyDatalineFileUpload
import org.ntqqrev.acidify.internal.util.md5
import org.ntqqrev.acidify.internal.util.readUInt32BE
import org.ntqqrev.acidify.spi.AsyncMediaReader
import org.ntqqrev.acidify.spi.MediaSource
import org.ntqqrev.acidify.spi.readFully
import kotlin.time.Duration.Companion.milliseconds

/**
 * HTTP `/ftn_handler` binary chunked uploader (`FTNHandlerBlock`, magic `0xABCD9876`, cmd `1007`)
 * verified from NTQQ `DoFtnHandlerUpload` and `lthttpchannelex.cpp`.
 */
internal object DatalineFtnUploader {
    internal const val FTN_MAGIC: Int = 0xABCD9876.toInt()
    internal const val FTN_CMD_UPLOAD: Int = 1007
    internal const val COMMON_HEADER_SIZE: Int = 16
    internal const val RESPONSE_BODY_SIZE: Int = 9
    internal const val MIN_RESPONSE_SIZE: Int = COMMON_HEADER_SIZE + RESPONSE_BODY_SIZE

    private const val DEFAULT_PACK_SIZE: Int = 256 * 1024
    private const val MIN_PACK_SIZE: Int = 16 * 1024
    private const val MAX_PACK_SIZE: Int = 1024 * 1024
    private const val SKIP_BUFFER_SIZE: Int = 64 * 1024
    private const val MAX_CHUNK_RETRIES: Int = 3
    private const val USER_AGENT: String = "Mozilla/5.0 (compatible; MSIE 10.0; Windows NT 6.2)"

    internal data class Endpoint(
        val scheme: String,
        val host: String,
        val port: Int,
    ) {
        fun buildFtnHandlerUrl(chunkMd5Hex: String): String =
            "$scheme://$host:$port/ftn_handler?bmd5=$chunkMd5Hex"

        fun buildUkeyUploadUrl(ukeyHex: String, fileKeyHex: String, fileSize: Long): String =
            "$scheme://$host:$port/?ukey=$ukeyHex&filekey=$fileKeyHex&filesize=$fileSize"
    }

    internal data class BlockResponse(
        val retCode: Int,
        val seq: Int,
        val flag: Int,
        val nextOffset: Long,
    )

    internal fun buildEndpoints(resp: ApplyDatalineFileUpload.Resp): List<Endpoint> {
        val result = mutableListOf<Endpoint>()
        fun addUnique(scheme: String, host: String, port: Int) {
            if (host.isEmpty() || port <= 0) return
            val ep = Endpoint(scheme, host, port)
            if (ep !in result) {
                result += ep
            }
        }

        if (resp.httpsDomain.isNotEmpty()) {
            addUnique("https", resp.httpsDomain, if (resp.httpsPort > 0) resp.httpsPort else 443)
        }
        val httpPort = resp.uploadPort
        if (httpPort > 0) {
            addUnique("http", resp.uploadDomain, httpPort)
            addUnique("http", resp.uploadDns, httpPort)
            addUnique("http", resp.uploadIp, httpPort)
            for (ip in resp.uploadIpList) {
                addUnique("http", ip, httpPort)
            }
        }
        return result
    }

    /**
     * Serializes a single `FTNHandlerBlock` request frame (16-byte common header + block header + raw chunk).
     */
    internal fun packBlock(
        seq: Int,
        ukey: ByteArray,
        fileKey: ByteArray,
        fileSize: Long,
        offset: Long,
        chunk: ByteArray,
        chunkLength: Int = chunk.size,
    ): ByteArray {
        require(ukey.size <= 0xFFFF) { "ukey too large: ${ukey.size}" }
        require(fileKey.size <= 0xFFFF) { "fileKey too large: ${fileKey.size}" }
        require(chunkLength in 0..chunk.size) { "Invalid chunkLength=$chunkLength for buffer size=${chunk.size}" }

        val bodyLen = 2 + ukey.size + 2 + fileKey.size + 20 + chunkLength
        val out = ByteArray(COMMON_HEADER_SIZE + bodyLen)
        var pos = 0

        // 16-byte common header (all big-endian)
        pos = writeInt32BE(out, pos, FTN_MAGIC)
        pos = writeInt32BE(out, pos, FTN_CMD_UPLOAD)
        pos = writeInt32BE(out, pos, seq)
        pos = writeInt32BE(out, pos, bodyLen)

        // Block body header (all big-endian)
        pos = writeUInt16BE(out, pos, ukey.size)
        ukey.copyInto(out, pos)
        pos += ukey.size

        pos = writeUInt16BE(out, pos, fileKey.size)
        fileKey.copyInto(out, pos)
        pos += fileKey.size

        pos = writeInt32BE(out, pos, (fileSize and 0xFFFFFFFFL).toInt())
        pos = writeInt32BE(out, pos, (offset and 0xFFFFFFFFL).toInt())
        pos = writeInt32BE(out, pos, chunkLength)
        pos = writeInt32BE(out, pos, (fileSize ushr 32).toInt())
        pos = writeInt32BE(out, pos, (offset ushr 32).toInt())

        if (chunkLength > 0) {
            chunk.copyInto(out, pos, 0, chunkLength)
        }
        return out
    }

    /**
     * Parses a `FTNHandlerBlock` response frame (16-byte common header + 9-byte upload ack body).
     */
    internal fun parseResponse(bytes: ByteArray): BlockResponse {
        require(bytes.size >= COMMON_HEADER_SIZE) {
            "FTN response too short: ${bytes.size} bytes (expected >= $COMMON_HEADER_SIZE)"
        }
        val magic = bytes.readUInt32BE(0).toInt()
        require(magic == FTN_MAGIC) {
            "Invalid FTN response magic: 0x${magic.toUInt().toString(16)}"
        }
        val retCode = bytes.readUInt32BE(4).toInt()
        val seq = bytes.readUInt32BE(8).toInt()
        if (retCode != 0) {
            return BlockResponse(retCode = retCode, seq = seq, flag = 0, nextOffset = 0L)
        }
        require(bytes.size >= MIN_RESPONSE_SIZE) {
            "FTN response body truncated: ${bytes.size} bytes (expected >= $MIN_RESPONSE_SIZE)"
        }
        val flag = bytes[COMMON_HEADER_SIZE].toInt() and 0xFF
        val nextOffsetLow = bytes.readUInt32BE(COMMON_HEADER_SIZE + 1)
        val nextOffsetHigh = bytes.readUInt32BE(COMMON_HEADER_SIZE + 5)
        val nextOffset = (nextOffsetHigh shl 32) or (nextOffsetLow and 0xFFFFFFFFL)
        return BlockResponse(
            retCode = 0,
            seq = seq,
            flag = flag,
            nextOffset = nextOffset,
        )
    }

    internal suspend fun upload(
        client: AcidifyClient<*>,
        source: MediaSource,
        fileSize: Long,
        fileMd5: ByteArray,
        fileKey: ByteArray,
        uploadResp: ApplyDatalineFileUpload.Resp,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ) {
        val endpoints = buildEndpoints(uploadResp)
        check(endpoints.isNotEmpty()) {
            "No FTN upload endpoint available in ApplyDatalineFileUpload response"
        }
        check(uploadResp.uploadKey.isNotEmpty()) {
            "Empty uploadKey in ApplyDatalineFileUpload response"
        }

        if (uploadResp.uploadMethod == 1) {
            uploadViaUkey(
                client = client,
                endpoints = endpoints,
                source = source,
                fileSize = fileSize,
                fileMd5 = fileMd5,
                uploadResp = uploadResp,
                onProgress = onProgress,
            )
            return
        }

        val packSize = (if (uploadResp.packSize > 0) uploadResp.packSize else DEFAULT_PACK_SIZE)
            .coerceIn(MIN_PACK_SIZE, MAX_PACK_SIZE)

        var endpointIndex = 0
        var seq = 0
        var targetOffset = uploadResp.uploadedSize.coerceIn(0L, fileSize)
        var reader: AsyncMediaReader? = null
        var readerOffset = 0L

        try {
            if (targetOffset > 0L) {
                onProgress?.invoke(targetOffset, fileSize)
            }

            while (true) {
                val chunkLen = if (fileSize == 0L) {
                    0
                } else {
                    minOf(packSize.toLong(), fileSize - targetOffset).toInt()
                }

                val chunkBytes = if (chunkLen == 0) {
                    ByteArray(0)
                } else {
                    if (reader == null || readerOffset > targetOffset) {
                        reader?.close()
                        reader = source.openAsyncReader()
                        readerOffset = 0L
                    }
                    if (readerOffset < targetOffset) {
                        skipBytes(reader, targetOffset - readerOffset)
                        readerOffset = targetOffset
                    }
                    ByteArray(chunkLen).also { buf ->
                        reader.readFully(buf, 0, chunkLen)
                        readerOffset += chunkLen
                    }
                }

                val chunkMd5Hex = chunkBytes.md5().toHexString()
                val packet = packBlock(
                    seq = seq,
                    ukey = uploadResp.uploadKey,
                    fileKey = fileKey,
                    fileSize = fileSize,
                    offset = targetOffset,
                    chunk = chunkBytes,
                )

                val response = sendFtnHandlerChunkWithRetry(
                    client = client,
                    endpoints = endpoints,
                    startEndpointIndex = endpointIndex,
                    chunkMd5Hex = chunkMd5Hex,
                    offset = targetOffset,
                    packet = packet,
                    ukeySize = uploadResp.uploadKey.size,
                    fileKeySize = fileKey.size,
                    chunkLen = chunkLen,
                    onEndpointSelected = { endpointIndex = it },
                )

                if (response.retCode != 0) {
                    throw IllegalStateException(
                        "FTN upload rejected chunk at offset=$targetOffset with retCode=${response.retCode}",
                    )
                }

                seq++
                if (response.flag == 1) {
                    onProgress?.invoke(fileSize, fileSize)
                    break
                }

                if (fileSize == 0L) {
                    onProgress?.invoke(0L, 0L)
                    break
                }

                val advanced = if (response.nextOffset > targetOffset) {
                    response.nextOffset
                } else {
                    targetOffset + chunkLen
                }
                targetOffset = advanced.coerceAtMost(fileSize)
                onProgress?.invoke(targetOffset, fileSize)

                if (targetOffset >= fileSize) {
                    break
                }
            }
        } finally {
            withContext(NonCancellable) {
                reader?.close()
            }
        }
    }

    /**
     * Fallback uploader for `APPLY_UPLOAD_V2` responses with `uploadMethod == 1`
     * (`DoFtnUkeyUpload` in NTQQ: `POST /?ukey=<hex>&filekey=<md5Hex>&filesize=<size>`).
     */
    private suspend fun uploadViaUkey(
        client: AcidifyClient<*>,
        endpoints: List<Endpoint>,
        source: MediaSource,
        fileSize: Long,
        fileMd5: ByteArray,
        uploadResp: ApplyDatalineFileUpload.Resp,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)?,
    ) {
        val packSize = (if (uploadResp.packSize > 0) uploadResp.packSize else DEFAULT_PACK_SIZE)
            .coerceIn(MIN_PACK_SIZE, MAX_PACK_SIZE)
        val ukeyHex = uploadResp.uploadKey.toHexString()
        val fileKeyHex = fileMd5.toHexString()
        var endpointIndex = 0
        var targetOffset = uploadResp.uploadedSize.coerceIn(0L, fileSize)
        var reader: AsyncMediaReader? = null
        var readerOffset = 0L

        try {
            if (targetOffset > 0L) {
                onProgress?.invoke(targetOffset, fileSize)
            }
            while (targetOffset < fileSize || (fileSize == 0L && targetOffset == 0L)) {
                val chunkLen = if (fileSize == 0L) 0 else minOf(packSize.toLong(), fileSize - targetOffset).toInt()
                val chunkBytes = if (chunkLen == 0) {
                    ByteArray(0)
                } else {
                    if (reader == null || readerOffset > targetOffset) {
                        reader?.close()
                        reader = source.openAsyncReader()
                        readerOffset = 0L
                    }
                    if (readerOffset < targetOffset) {
                        skipBytes(reader, targetOffset - readerOffset)
                        readerOffset = targetOffset
                    }
                    ByteArray(chunkLen).also { buf ->
                        reader.readFully(buf, 0, chunkLen)
                        readerOffset += chunkLen
                    }
                }

                var lastError: Throwable? = null
                val totalAttempts = maxOf(MAX_CHUNK_RETRIES, endpoints.size)
                var nextOffset = targetOffset + chunkLen
                var succeeded = false
                for (attempt in 0 until totalAttempts) {
                    val idx = (endpointIndex + attempt) % endpoints.size
                    val url = endpoints[idx].buildUkeyUploadUrl(ukeyHex, fileKeyHex, fileSize)
                    try {
                        val httpResp = client.httpClient.post(url) {
                            header(HttpHeaders.UserAgent, USER_AGENT)
                            header(HttpHeaders.ContentType, ContentType.Application.OctetStream.toString())
                            if (chunkLen > 0) {
                                header(HttpHeaders.Range, "bytes=$targetOffset-${targetOffset + chunkLen - 1}")
                            }
                            setBody(chunkBytes)
                        }
                        if (!httpResp.status.isSuccess()) {
                            val userRet = httpResp.headers["User-ReturnCode"]
                            val errMsg = httpResp.headers["Err-msg"]
                            throw IllegalStateException(
                                "FTN ukey HTTP POST failed with status ${httpResp.status.value} " +
                                        "(User-ReturnCode=$userRet, Err-msg=$errMsg) at $url",
                            )
                        }
                        val rangeHdr = httpResp.headers[HttpHeaders.Range]?.trim()
                        val parsedRange = rangeHdr?.toLongOrNull()
                        if (parsedRange != null && parsedRange > targetOffset) {
                            nextOffset = parsedRange
                        }
                        endpointIndex = idx
                        succeeded = true
                        break
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        lastError = e
                        if (attempt + 1 < totalAttempts) {
                            delay((500L shl attempt.coerceAtMost(3)).milliseconds)
                        }
                    }
                }
                if (!succeeded) {
                    throw IllegalStateException(
                        "FTN ukey chunk upload failed after $totalAttempts attempts at offset=$targetOffset: ${lastError?.message}",
                        lastError,
                    )
                }

                targetOffset = nextOffset.coerceAtMost(fileSize)
                onProgress?.invoke(targetOffset, fileSize)
                if (fileSize == 0L || targetOffset >= fileSize) break
            }
        } finally {
            withContext(NonCancellable) {
                reader?.close()
            }
        }
    }

    private suspend fun sendFtnHandlerChunkWithRetry(
        client: AcidifyClient<*>,
        endpoints: List<Endpoint>,
        startEndpointIndex: Int,
        chunkMd5Hex: String,
        offset: Long,
        packet: ByteArray,
        ukeySize: Int,
        fileKeySize: Int,
        chunkLen: Int,
        onEndpointSelected: (Int) -> Unit,
    ): BlockResponse {
        var lastError: Throwable? = null
        val totalAttempts = maxOf(MAX_CHUNK_RETRIES, endpoints.size)
        for (attempt in 0 until totalAttempts) {
            val idx = (startEndpointIndex + attempt) % endpoints.size
            val endpoint = endpoints[idx]
            val url = endpoint.buildFtnHandlerUrl(chunkMd5Hex)
            try {
                val httpResp = client.httpClient.post(url) {
                    header(HttpHeaders.UserAgent, USER_AGENT)
                    header(HttpHeaders.ContentType, ContentType.Application.OctetStream.toString())
                    if (packet.isNotEmpty()) {
                        header(HttpHeaders.Range, "bytes=$offset-${offset + packet.size - 1}")
                    }
                    setBody(packet)
                }
                if (!httpResp.status.isSuccess()) {
                    val userRet = httpResp.headers["User-ReturnCode"]
                    val errMsg = httpResp.headers["Err-msg"]
                    throw IllegalStateException(
                        "FTN HTTP POST failed with status ${httpResp.status.value} " +
                                "(User-ReturnCode=$userRet, Err-msg=$errMsg, ukeyLen=$ukeySize, " +
                                "fileKeyLen=$fileKeySize, chunkLen=$chunkLen, packetLen=${packet.size}) at $url",
                    )
                }
                val parsed = parseResponse(httpResp.readRawBytes())
                onEndpointSelected(idx)
                return parsed
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                lastError = e
                if (attempt + 1 < totalAttempts) {
                    delay((500L shl attempt.coerceAtMost(3)).milliseconds)
                }
            }
        }
        throw IllegalStateException(
            "FTN chunk upload failed after $totalAttempts attempts at offset=$offset: ${lastError?.message}",
            lastError,
        )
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
