package org.ntqqrev.acidify.internal.context

import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.proto.message.media.*
import org.ntqqrev.acidify.internal.service.system.FetchHighwayInfo
import org.ntqqrev.acidify.internal.util.md5
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.internal.util.readUInt32BE
import org.ntqqrev.acidify.internal.util.toIpString
import org.ntqqrev.acidify.logging.Logger
import org.ntqqrev.acidify.model.message.MessageScene
import org.ntqqrev.acidify.spi.MediaSource
import org.ntqqrev.acidify.spi.readFully
import org.ntqqrev.acidify.spi.use
import kotlin.time.Duration.Companion.milliseconds

internal class HighwayContext(
    private val client: AcidifyClient<*>,
) {
    private val logger: Logger = client.createLogger("HighwayContext")
    private val sessionMutex = Mutex()
    private var highwayHost: String = ""
    private var highwayPort: Int = 0
    private var sigSession: ByteArray = ByteArray(0)

    companion object {
        const val MAX_BLOCK_SIZE = 1024 * 1024 // 1MB
    }

    private class HighwaySessionInfo(
        val host: String,
        val port: Int,
        val sigSession: ByteArray,
    )

    internal suspend fun prepare() {
        sessionMutex.withLock {
            fetchHighwaySessionLocked()
        }
    }

    internal suspend fun clear() {
        sessionMutex.withLock {
            highwayHost = ""
            highwayPort = 0
            sigSession = ByteArray(0)
        }
    }

    private suspend fun ensureSession(): HighwaySessionInfo = sessionMutex.withLock {
        if (highwayHost.isNotEmpty() && highwayPort > 0 && sigSession.isNotEmpty()) {
            HighwaySessionInfo(highwayHost, highwayPort, sigSession)
        } else {
            fetchHighwaySessionLocked()
        }
    }

    private suspend fun fetchHighwaySessionLocked(): HighwaySessionInfo {
        val highwayInfo = client.callService(FetchHighwayInfo)
        val (host, port) = highwayInfo.servers[1]?.firstOrNull()
            ?: error("No Highway server available for service type 1")
        highwayHost = host
        highwayPort = port
        sigSession = highwayInfo.sigSession
        logger.d { "Configured Highway server: $host:$port" }
        return HighwaySessionInfo(host, port, highwayInfo.sigSession)
    }

    private suspend fun upload(
        cmd: Int,
        source: MediaSource,
        dataSize: Long,
        md5: ByteArray,
        extendInfo: ByteArray,
        timeout: Long = 1200_000L, // 1200 seconds
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        val sessionInfo = ensureSession()
        try {
            withTimeout(timeout.milliseconds) {
                val session = HttpSession(
                    client = client,
                    logger = logger,
                    httpClient = client.httpClient,
                    highwayHost = sessionInfo.host,
                    highwayPort = sessionInfo.port,
                    sigSession = sessionInfo.sigSession,
                    cmd = cmd,
                    source = source,
                    dataSize = dataSize,
                    md5 = md5,
                    extendInfo = extendInfo,
                    onProgress = onProgress,
                )
                session.upload()
            }
        } catch (_: TimeoutCancellationException) {
            throw Exception("Highway upload timed out (${timeout / 1000}s)")
        }
    }

    internal suspend fun uploadImage(
        imageSource: MediaSource,
        imageSize: Long,
        imageMd5: ByteArray,
        imageSha1: ByteArray,
        uploadResp: UploadResp,
        messageScene: MessageScene,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        val cmd = if (messageScene == MessageScene.FRIEND) 1003 else 1004
        upload(
            cmd = cmd,
            source = imageSource,
            dataSize = imageSize,
            md5 = imageMd5,
            extendInfo = buildExtendInfo(uploadResp, imageSha1),
            onProgress = onProgress,
        )
    }

    internal suspend fun uploadRecord(
        recordSource: MediaSource,
        recordSize: Long,
        recordMd5: ByteArray,
        recordSha1: ByteArray,
        uploadResp: UploadResp,
        messageScene: MessageScene,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        upload(
            cmd = if (messageScene == MessageScene.FRIEND) 1007 else 1008,
            source = recordSource,
            dataSize = recordSize,
            md5 = recordMd5,
            extendInfo = buildExtendInfo(uploadResp, recordSha1),
            onProgress = onProgress,
        )
    }

    internal suspend fun uploadVideo(
        videoSource: MediaSource,
        videoSize: Long,
        videoMd5: ByteArray,
        videoSha1: ByteArray,
        uploadResp: UploadResp,
        messageScene: MessageScene,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        upload(
            cmd = if (messageScene == MessageScene.FRIEND) 1001 else 1005,
            source = videoSource,
            dataSize = videoSize,
            md5 = videoMd5,
            extendInfo = buildExtendInfo(uploadResp, videoSha1),
            onProgress = onProgress,
        )
    }

    internal suspend fun uploadVideoThumbnail(
        thumbnailSource: MediaSource,
        thumbnailSize: Long,
        thumbnailMd5: ByteArray,
        thumbnailSha1: ByteArray,
        uploadResp: UploadResp,
        messageScene: MessageScene,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        upload(
            cmd = if (messageScene == MessageScene.FRIEND) 1002 else 1006,
            source = thumbnailSource,
            dataSize = thumbnailSize,
            md5 = thumbnailMd5,
            extendInfo = buildExtendInfo(uploadResp, thumbnailSha1, subFileInfoIdx = 0),
            onProgress = onProgress,
        )
    }

    private fun buildExtendInfo(
        uploadResp: UploadResp,
        sha1: ByteArray,
        subFileInfoIdx: Int? = null,
    ): ByteArray {
        val msgInfo = uploadResp.msgInfoBuf.pbDecode<MsgInfo>()
        val msgInfoBodyList: List<MsgInfoBody> = msgInfo.msgInfoBody
        val index = msgInfoBodyList[0].index
        val subFileInfo = subFileInfoIdx?.let { uploadResp.subFileInfos.getOrNull(it) }
        val ipv4s = subFileInfo?.iPv4s ?: uploadResp.iPv4s

        return NTV2RichMediaHighwayExt(
            fileUuid = index.fileUuid,
            uKey = subFileInfo?.uKey ?: uploadResp.uKey,
            network = NTHighwayNetwork(
                iPv4s = ipv4s.map { ipv4 ->
                    NTHighwayIPv4(
                        domain = NTHighwayDomain(
                            isEnable = true,
                            iP = ipv4.outIP.toIpString(),
                        ),
                        port = ipv4.outPort,
                    )
                },
            ),
            msgInfoBody = msgInfoBodyList,
            blockSize = MAX_BLOCK_SIZE,
            hash = NTHighwayHash(
                fileSha1 = listOf(sha1),
            ),
        ).pbEncode()
    }

    internal suspend fun uploadAvatar(
        imageSource: MediaSource,
        imageMd5: ByteArray,
    ) {
        upload(90, imageSource, imageSource.size, imageMd5, ByteArray(0))
    }

    internal suspend fun uploadGroupAvatar(
        groupUin: Long,
        imageSource: MediaSource,
        imageMd5: ByteArray,
    ) {
        val extra = GroupAvatarExtra(
            type = 101,
            groupUin = groupUin,
            field3 = GroupAvatarExtraField3(field1 = 1),
            field5 = 3,
            field6 = 1,
        ).pbEncode()
        upload(3000, imageSource, imageSource.size, imageMd5, extra)
    }

    internal suspend fun uploadPrivateFile(
        receiverUin: Long,
        fileName: String,
        fileSource: MediaSource,
        fileSize: Long,
        fileMd5: ByteArray,
        fileSha1: ByteArray,
        md510M: ByteArray,
        fileTriSha1: ByteArray,
        fileId: String,
        uploadKey: ByteArray,
        uploadIpAndPorts: List<Pair<String, Int>>,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        val ext = FileUploadExt(
            unknown1 = 100,
            unknown2 = 1,
            unknown3 = 0,
            entry = FileUploadEntry(
                busiBuff = ExcitingBusiInfo(
                    senderUin = client.uin,
                    receiverUin = receiverUin,
                ),
                fileEntry = ExcitingFileEntry(
                    fileSize = fileSize,
                    md5 = fileMd5,
                    checkKey = fileSha1,
                    md510M = md510M,
                    sha3 = fileTriSha1,
                    fileId = fileId,
                    uploadKey = uploadKey,
                ),
                clientInfo = ExcitingClientInfo(
                    clientType = 3,
                    appId = "100",
                    terminalType = 3,
                    clientVer = "1.1.1",
                    unknown = 4,
                ),
                fileNameInfo = ExcitingFileNameInfo(
                    fileName = fileName,
                ),
                host = ExcitingHostConfig(
                    hosts = uploadIpAndPorts.map { (uploadIp, uploadPort) ->
                        ExcitingHostInfo(
                            url = ExcitingUrlInfo(
                                unknown = 1,
                                host = uploadIp,
                            ),
                            port = uploadPort,
                        )
                    },
                ),
            ),
            unknown200 = 1,
        ).pbEncode()

        upload(95, fileSource, fileSize, fileMd5, ext, onProgress = onProgress)
    }

    internal suspend fun uploadGroupFile(
        senderUin: Long,
        groupUin: Long,
        fileName: String,
        fileSource: MediaSource,
        fileSize: Long,
        fileMd5: ByteArray,
        md510M: ByteArray,
        fileId: String,
        fileKey: ByteArray,
        checkKey: ByteArray,
        uploadIp: String,
        uploadPort: Int,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        val ext = FileUploadExt(
            unknown1 = 100,
            unknown2 = 1,
            entry = FileUploadEntry(
                busiBuff = ExcitingBusiInfo(
                    senderUin = senderUin,
                    receiverUin = groupUin,
                    groupCode = groupUin,
                ),
                fileEntry = ExcitingFileEntry(
                    fileSize = fileSize,
                    md5 = fileMd5,
                    checkKey = fileKey,
                    md510M = md510M,
                    fileId = fileId,
                    uploadKey = checkKey,
                ),
                clientInfo = ExcitingClientInfo(
                    clientType = 3,
                    appId = "100",
                    terminalType = 3,
                    clientVer = "1.1.1",
                    unknown = 4,
                ),
                fileNameInfo = ExcitingFileNameInfo(
                    fileName = fileName,
                ),
                host = ExcitingHostConfig(
                    hosts = listOf(
                        ExcitingHostInfo(
                            url = ExcitingUrlInfo(
                                unknown = 1,
                                host = uploadIp,
                            ),
                            port = uploadPort,
                        ),
                    ),
                ),
            ),
        ).pbEncode()

        upload(71, fileSource, fileSize, fileMd5, ext, onProgress = onProgress)
    }

    private class HttpSession(
        private val client: AcidifyClient<*>,
        private val logger: Logger,
        private val httpClient: HttpClient,
        private val highwayHost: String,
        private val highwayPort: Int,
        private val sigSession: ByteArray,
        private val cmd: Int,
        private val source: MediaSource,
        private val dataSize: Long,
        private val md5: ByteArray,
        private val extendInfo: ByteArray,
        private val onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        suspend fun upload() {
            var offset = 0L
            source.openAsyncReader().use { reader ->
                while (offset < dataSize) {
                    val blockSize = minOf(MAX_BLOCK_SIZE.toLong(), dataSize - offset).toInt()
                    val block = ByteArray(blockSize)
                    reader.readFully(block)
                    uploadBlock(block, offset)
                    val uploaded = offset + blockSize.toLong()
                    val progress = uploaded * 100L / dataSize
                    logger.v { "Highway upload progress: $progress%" }
                    if (onProgress != null) {
                        onProgress(uploaded, dataSize)
                    }
                    offset += blockSize
                }
            }
        }

        private suspend fun uploadBlock(block: ByteArray, offset: Long) {
            val blockMd5 = block.md5()
            val head = buildPicUpHead(offset, block.size, blockMd5)
            val frame = packFrame(head, block)

            val serverUrl =
                "http://$highwayHost:$highwayPort/cgi-bin/httpconn?htcmd=0x6FF0087&uin=${client.uin}"

            val response = httpClient.post(serverUrl) {
                headers {
                    append(HttpHeaders.Connection, "Keep-Alive")
                    append(HttpHeaders.AcceptEncoding, "identity")
                    append(HttpHeaders.UserAgent, "Mozilla/5.0 (compatible; MSIE 10.0; Windows NT 6.2)")
                    append(HttpHeaders.ContentLength, frame.size.toString())
                }
                setBody(frame)
            }
            val (responseHead, _) = unpackFrame(response.readRawBytes())

            val headData = responseHead.pbDecode<RespDataHighwayHead>()
            val errorCode = headData.errorCode

            if (errorCode != 0) {
                throw Exception("[Highway] HTTP upload failed with code $errorCode")
            }
        }

        private fun buildPicUpHead(offset: Long, bodyLength: Int, bodyMd5: ByteArray): ByteArray {
            return ReqDataHighwayHead(
                msgBaseHead = DataHighwayHead(
                    version = 1,
                    uin = client.uin.toString(),
                    command = "PicUp.DataUp",
                    seq = 0,
                    retryTimes = 0,
                    appId = 1600001604,
                    dataFlag = 16,
                    commandId = cmd,
                ),
                msgSegHead = SegHead(
                    serviceId = 0,
                    filesize = dataSize,
                    dataOffset = offset,
                    dataLength = bodyLength,
                    serviceTicket = sigSession,
                    md5 = bodyMd5,
                    fileMd5 = this@HttpSession.md5,
                    cacheAddr = 0,
                    cachePort = 0,
                ),
                bytesReqExtendInfo = extendInfo,
                timestamp = 0L,
                msgLoginSigHead = LoginSigHead(
                    uint32LoginSigType = 8,
                    appId = 1600001604,
                ),
            ).pbEncode()
        }

        private fun packFrame(head: ByteArray, body: ByteArray): ByteArray = Buffer().apply {
            writeByte(0x28)
            writeInt(head.size)
            writeInt(body.size)
            write(head)
            write(body)
            writeByte(0x29)
        }.readByteArray()

        private fun unpackFrame(frame: ByteArray): Pair<ByteArray, ByteArray> {
            require(frame.size >= 10 && frame[0] == 0x28.toByte() && frame[frame.size - 1] == 0x29.toByte()) {
                "Invalid Highway frame"
            }

            val headLen = frame.readUInt32BE(1).toInt()
            val bodyLen = frame.readUInt32BE(5).toInt()
            val head = frame.copyOfRange(9, 9 + headLen)
            val body = frame.copyOfRange(9 + headLen, 9 + headLen + bodyLen)

            return head to body
        }
    }
}
