package org.ntqqrev.acidify.internal.context

import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.ntqqrev.acidify.common.MediaSource
import org.ntqqrev.acidify.common.readFully
import org.ntqqrev.acidify.common.use
import org.ntqqrev.acidify.internal.AbstractClient
import org.ntqqrev.acidify.internal.crypto.hash.SHA1Stream
import org.ntqqrev.acidify.internal.proto.message.media.FlashTransferSha1StateV
import org.ntqqrev.acidify.internal.proto.message.media.FlashTransferUploadBody
import org.ntqqrev.acidify.internal.proto.message.media.FlashTransferUploadReq
import org.ntqqrev.acidify.internal.proto.message.media.FlashTransferUploadResp
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.internal.util.sha1

internal class FlashTransferContext(client: AbstractClient) : AbstractContext(client) {
    private val httpClient = HttpClient()
    private val url = "https://multimedia.qfile.qq.com/sliceupload"

    companion object {
        const val CHUNK_SIZE = 1024 * 1024 // 1MB
    }

    suspend fun uploadFile(
        uKey: String,
        appId: Int,
        source: MediaSource,
        size: Long,
        onProgress: ((Long, Long) -> Unit)? = null,
    ): Boolean {
        val chunkCount = ((size + CHUNK_SIZE - 1) / CHUNK_SIZE).toInt()
        val sha1StateList = mutableListOf<ByteArray>()
        val sha1Stream = SHA1Stream()
        source.openAsyncReader().use { scanReader ->
            for (i in 0 until chunkCount) {
                val chunkSize = minOf(CHUNK_SIZE.toLong(), size - i.toLong() * CHUNK_SIZE).toInt()
                val chunkBuffer = ByteArray(chunkSize)
                scanReader.readFully(chunkBuffer)
                sha1Stream.update(chunkBuffer)
                val digest = ByteArray(20)
                if (i != chunkCount - 1) {
                    sha1Stream.hash(digest, false)
                } else {
                    sha1Stream.final(digest)
                }
                sha1StateList.add(digest)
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
                    body = uploadBuffer
                )
                val uploaded = (chunkStart + chunkLength).toLong()
                val progress = uploaded * 100L / size
                logger.d { "FlashTransfer 上传进度: $progress%" }
                if (!success) {
                    return false
                }
                onProgress?.invoke(uploaded, size)
            }
        }
        return true
    }

    private suspend fun uploadChunk(
        uKey: String,
        appId: Int,
        start: Int,
        sha1StateList: List<ByteArray>,
        body: ByteArray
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
                    state = sha1StateList
                ),
                body = body,
            )
        )
        val payload = req.pbEncode()
        try {
            val response = httpClient.post(url) {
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
                logger.e { "FlashTransfer 上传块 $start 失败: ${response.status}, ${responseBytes.toHexString()}" }
                return false
            }
            val resp = responseBytes.pbDecode<FlashTransferUploadResp>()
            val status = resp.status
            if (status != "success") {
                logger.e { "FlashTransfer 上传块 $start 失败: $status" }
                return false
            }
            return true
        } catch (e: Exception) {
            if (e is CancellationException) {
                currentCoroutineContext().ensureActive()
            }
            logger.e(e) { "FlashTransfer 上传块 $start 异常: ${e.message}" }
            return false
        }
    }
}