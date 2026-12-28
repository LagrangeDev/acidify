package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.ProtocolKind
import org.ntqqrev.acidify.internal.dataline.DatalineFtnUploader
import org.ntqqrev.acidify.internal.dataline.DatalineTextEncoder
import org.ntqqrev.acidify.internal.proto.message.extra.DatalineSendMsgBody
import org.ntqqrev.acidify.internal.service.dataline.SendDatalineMessage
import org.ntqqrev.acidify.internal.service.file.ApplyDatalineFileUpload
import org.ntqqrev.acidify.internal.service.message.ReportMessageRead
import org.ntqqrev.acidify.internal.util.MediaSourceMetadata
import org.ntqqrev.acidify.model.dataline.DatalineDeviceType
import org.ntqqrev.acidify.model.dataline.DatalineFileDownloadInfo
import org.ntqqrev.acidify.model.dataline.DatalineFileSendResult
import org.ntqqrev.acidify.model.dataline.DatalineSendResult
import org.ntqqrev.acidify.model.message.OutgoingSegment
import org.ntqqrev.acidify.spi.MediaSource
import org.ntqqrev.acidify.spi.MediaSource.Companion.toMediaSource
import kotlin.random.Random
import kotlin.time.Clock

/**
 * Own-account cross-device QQ Dataline (`0x211_0x7`) messaging, FTN file transfer,
 * and read-receipt operations.
 */
public class DatalineApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    /**
     * Sends a plain text message to another device logged into the same account
     * (`0x211_0x7`, `sub_cmd = 4`, `type = 1`).
     *
     * Messages longer than 160 units are automatically split into multi-packet
     * fragments sharing a single `sessionId`.
     */
    public suspend fun sendText(
        target: DatalineDeviceType,
        text: String,
    ): DatalineSendResult = sendMessage(
        target = target,
        segments = listOf(OutgoingSegment.Text(text)),
    )

    /**
     * Sends text and system face segments to another device logged into the same account
     * (`0x211_0x7`, `sub_cmd = 4`, `type = 1`).
     *
     * Only [OutgoingSegment.Text] and [OutgoingSegment.Face] (`faceId in 0..255`) are supported.
     * Use [sendFile] to transfer files.
     */
    public suspend fun sendMessage(
        target: DatalineDeviceType,
        segments: List<OutgoingSegment>,
    ): DatalineSendResult {
        requireValidTarget(target)
        val chunks = DatalineTextEncoder.encodeChunks(segments)
        val sessionId = generateSessionId()
        val self = selfDevice()
        val header = SendDatalineMessage.buildHeader(self, target)

        var lastSequence = 0L
        var lastSendTime = 0L
        chunks.forEachIndexed { index, chunk ->
            val body = DatalineSendMsgBody(
                subCmd = SendDatalineMessage.SUB_CMD_GENERIC,
                msgHeader = header,
                genericSubCmd = DatalineSendMsgBody.GenericSubCmd(
                    sessionId = sessionId,
                    size = chunks.size,
                    index = index,
                    type = SendDatalineMessage.GENERIC_TYPE_TEXT,
                    textMsg = DatalineSendMsgBody.QQDataTextMsg(
                        items = listOf(
                            DatalineSendMsgBody.QQDataTextMsg.MsgItem(
                                type = 1,
                                text = chunk,
                            ),
                        ),
                    ),
                ),
            )
            val result = client.callService(
                SendDatalineMessage,
                SendDatalineMessage.Req(
                    srcDevice = self,
                    dstDevice = target,
                    body = body,
                    clientSequence = Random.nextInt(1, Int.MAX_VALUE).toLong(),
                    random = Random.nextInt(1, Int.MAX_VALUE),
                ),
            )
            lastSequence = result.sequence
            lastSendTime = result.sendTime
        }

        return DatalineSendResult(
            sessionId = sessionId,
            sequence = lastSequence,
            sendTime = lastSendTime,
            packetCount = chunks.size,
        )
    }

    /**
     * Uploads a file to QQ FTN (`APPLY_UPLOAD_V3-1700` for `<= 100 MB` or
     * `APPLY_UPLOAD_V2-1600` for `> 100 MB`, followed by `/ftn_handler` chunk upload
     * when not an instant-upload hit) and sends the `FTNNotify` (`0x211_0x7`, `sub_cmd = 1`)
     * to [target].
     */
    public suspend fun sendFile(
        target: DatalineDeviceType,
        fileName: String,
        source: MediaSource,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): DatalineFileSendResult {
        requireValidTarget(target)
        require(fileName.isNotEmpty()) { "fileName must not be empty" }

        val metadata = MediaSourceMetadata.from(source)
        val useV2 = metadata.size > ApplyDatalineFileUpload.LARGE_FILE_THRESHOLD
        val applyService = if (useV2) ApplyDatalineFileUpload.V2 else ApplyDatalineFileUpload.V3
        val uploadResp = client.callService(
            applyService,
            ApplyDatalineFileUpload.Req(
                fileName = fileName,
                fileSize = metadata.size,
                md510M = metadata.md510M,
                sha = if (useV2) metadata.triSha1 else metadata.sha1,
            ),
        )

        if (!uploadResp.fileExist) {
            val fileKey = uploadResp.sha.takeIf { it.isNotEmpty() } ?: metadata.sha1
            DatalineFtnUploader.upload(
                client = client,
                source = source,
                fileSize = metadata.size,
                fileMd5 = metadata.md5,
                fileKey = fileKey,
                uploadResp = uploadResp,
                onProgress = onProgress,
            )
        } else {
            onProgress?.invoke(metadata.size, metadata.size)
        }

        val sessionId = generateSessionId()
        val self = selfDevice()
        val header = SendDatalineMessage.buildHeader(self, target)
        val body = DatalineSendMsgBody(
            subCmd = SendDatalineMessage.SUB_CMD_FTN,
            msgHeader = header,
            ftnNotifies = listOf(
                DatalineSendMsgBody.FtnNotify(
                    sessionId = sessionId,
                    fileName = fileName,
                    fileIndex = uploadResp.fileUuid,
                    fileMd5 = metadata.md5,
                    fileLen = metadata.size,
                    originFileMd5 = metadata.md5,
                    originFileType = 0,
                ),
            ),
        )

        val sendResp = client.callService(
            SendDatalineMessage,
            SendDatalineMessage.Req(
                srcDevice = self,
                dstDevice = target,
                body = body,
                clientSequence = Random.nextInt(1, Int.MAX_VALUE).toLong(),
                random = Random.nextInt(1, Int.MAX_VALUE),
            ),
        )

        return DatalineFileSendResult(
            sessionId = sessionId,
            fileId = uploadResp.fileUuid,
            fileName = fileName,
            fileSize = metadata.size,
            fileMd5 = metadata.md5.toHexString(),
            sequence = sendResp.sequence,
            sendTime = sendResp.sendTime,
            instantUpload = uploadResp.fileExist,
        )
    }

    /**
     * Uploads raw byte data as a Dataline FTN file and notifies [target].
     */
    public suspend fun sendFile(
        target: DatalineDeviceType,
        fileName: String,
        data: ByteArray,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): DatalineFileSendResult = sendFile(
        target = target,
        fileName = fileName,
        source = data.toMediaSource(),
        onProgress = onProgress,
    )

    /**
     * Resolves full download endpoint metadata for a Dataline FTN file.
     */
    public suspend fun getFileDownloadInfo(
        fileId: String,
        ownerType: Int = 2,
    ): DatalineFileDownloadInfo = client.files.getDatalineFileDownloadInfo(
        fileId = fileId,
        ownerType = ownerType,
    )

    /**
     * Resolves a direct download URL for a Dataline FTN file.
     */
    public suspend fun getFileDownloadUrl(
        fileId: String,
        ownerType: Int = 2,
    ): String = client.files.getDatalineFileDownloadUrl(
        fileId = fileId,
        ownerType = ownerType,
    )

    /**
     * Marks a Dataline device conversation as read up to [timestamp] (Unix seconds)
     * via `trpc.msg.msg_svc.MsgService.SsoReadedReport`.
     */
    public suspend fun markRead(
        target: DatalineDeviceType,
        timestamp: Long = Clock.System.now().epochSeconds,
    ) {
        requireValidTarget(target)
        client.callService(
            ReportMessageRead,
            ReportMessageRead.Req(
                groupUin = null,
                targetUid = target.virtualUid,
                startSequence = 0L,
                time = timestamp,
            ),
        )
    }

    private fun selfDevice(): DatalineDeviceType = when (client.capabilities.kind) {
        ProtocolKind.PC -> DatalineDeviceType.PC
        ProtocolKind.ANDROID, ProtocolKind.HARMONY -> DatalineDeviceType.PHONE
    }

    private fun requireValidTarget(target: DatalineDeviceType) {
        require(target != DatalineDeviceType.UNKNOWN && target.virtualUid.isNotEmpty()) {
            "Target DatalineDeviceType must be a concrete device (PC, PHONE, or PAD), got $target"
        }
    }

    private fun generateSessionId(): Long {
        val tsPart = (Clock.System.now().toEpochMilliseconds() and 0x7FFF_FFFFL) shl 20
        val randPart = Random.nextLong(1L, 1L shl 20)
        return tsPart or randPart
    }
}
