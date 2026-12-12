package org.ntqqrev.acidify.internal.context

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.CancellationException
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.crypto.hash.SHA1Stream
import org.ntqqrev.acidify.internal.proto.message.media.FlashTransferSha1StateV
import org.ntqqrev.acidify.internal.proto.message.media.FlashTransferUploadBody
import org.ntqqrev.acidify.internal.proto.message.media.FlashTransferUploadReq
import org.ntqqrev.acidify.internal.proto.message.media.FlashTransferUploadResp
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.internal.util.sha1
import org.ntqqrev.acidify.logging.Logger
import org.ntqqrev.acidify.spi.MediaSource
import org.ntqqrev.acidify.spi.readFully
import org.ntqqrev.acidify.spi.use

internal class FlashTransferContext(
    private val client: AcidifyClient<*>,
) {
    private val logger: Logger = client.createLogger("FlashTransferContext")

    companion object {
        const val CHUNK_SIZE = 1024 * 1024 // 1MB
        private const val UPLOAD_URL = "https://multimedia.qfile.qq.com/sliceupload"
    }

    internal suspend fun uploadFile(
        uKey: String,
        appId: Int,
        source: MediaSource,
        size: Long,
        onProgress: ((Long, Long) -> Unit)? = null,
    ): Boolean {
        val chunkCount = ((size + CHUNK_SIZE - 1) / CHUNK_SIZE).toInt()
        val sha1Stream = SHA1Stream()
        val sha1StateList = source.openAsyncReader().use { scanReader ->
            List(chunkCount) { i ->
                val chunkSize = minOf(CHUNK_SIZE.toLong(), size - i.toLong() * CHUNK_SIZE).toInt()
                val chunkBuffer = ByteArray(chunkSize)
                scanReader.readFully(chunkBuffer)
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

        source.openAsyncReader().use { uploadReader ->
            for (i in 0 until chunkCount) {
                val chunkStart = i * CHUNK_SIZE
                val chunkLength = minOf(CHUNK_SIZE.toLong(), size - chunkStart.toLong()).toInt()
                val uploadBuffer = ByteArray(chunkLength)
                uploadReader.readFully(uploadBuffer)
                val success = uploadChunk(
                    uKey = uKey,
                    appId = appId,
                    start = chunkStart,
                    sha1StateList = sha1StateList,
                    body = uploadBuffer,
                )
                val uploaded = (chunkStart + chunkLength).toLong()
                val progress = uploaded * 100L / size
                logger.d { "FlashTransfer upload progress: $progress%" }
                if (!success) {
                    return false
                }
                if (onProgress != null) {
                    onProgress(uploaded, size)
                }
            }
        }
        return true
    }

    private suspend fun uploadChunk(
        uKey: String,
        appId: Int,
        start: Int,
        sha1StateList: List<ByteArray>,
        body: ByteArray,
    ): Boolean {
        val chunkSha1 = body.sha1()
        val end = start + body.size - 1
        val req = FlashTransferUploadReq(
            field1 = 0,
            appId = appId,
            field3 = 2,
            body = FlashTransferUploadBody(
                field1 = ByteArray(0),
                uKey = uKey,
                start = start,
                end = end,
                sha1 = chunkSha1,
                sha1StateV = FlashTransferSha1StateV(
                    state = sha1StateList,
                ),
                body = body,
            ),
        )
        val payload = req.pbEncode()
        try {
            val response = client.httpClient.post(UPLOAD_URL) {
                headers {
                    append(HttpHeaders.Accept, "*/*")
                    append(HttpHeaders.Expect, "100-continue")
                    append(HttpHeaders.Connection, "Keep-Alive")
                    append(HttpHeaders.AcceptEncoding, "gzip")
                }
                setBody(payload)
            }
            val responseBytes = response.readRawBytes()
            if (!response.status.isSuccess()) {
                logger.e { "FlashTransfer chunk $start upload failed: ${response.status}, ${responseBytes.toHexString()}" }
                return false
            }
            val resp = responseBytes.pbDecode<FlashTransferUploadResp>()
            val status = resp.status
            if (status != "success") {
                logger.e { "FlashTransfer chunk $start upload failed: $status" }
                return false
            }
            return true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.e(e) { "FlashTransfer chunk $start upload exception: ${e.message}" }
            return false
        }
    }
}
