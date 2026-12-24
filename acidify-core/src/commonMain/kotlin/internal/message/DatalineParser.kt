package org.ntqqrev.acidify.internal.message

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.ProtocolKind
import org.ntqqrev.acidify.internal.context.DatalineContext
import org.ntqqrev.acidify.internal.proto.message.CommonMessage
import org.ntqqrev.acidify.internal.proto.message.extra.DatalineMsgBody
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.toIpString
import org.ntqqrev.acidify.model.dataline.DatalineActionInfo
import org.ntqqrev.acidify.model.dataline.DatalineDeviceType
import org.ntqqrev.acidify.model.dataline.DatalineFtnFile
import org.ntqqrev.acidify.model.dataline.DatalineHeader
import org.ntqqrev.acidify.model.dataline.DatalineMessage
import org.ntqqrev.acidify.model.dataline.DatalineNfcFile
import org.ntqqrev.acidify.model.message.IncomingSegment
import org.ntqqrev.acidify.spi.FaceDetailProvider

/**
 * Decodes `0x211_0x7` (`type = 529`, `c2c_cmd = 7`) cross-device Dataline messages
 * (`DatalineMsgCodec::DecodeSvrMsg` in NTQQ).
 */
internal object DatalineParser {
    internal const val MSG_TYPE_DATALINE = 529
    internal const val C2C_CMD_DATALINE = 7

    private const val SUB_CMD_FTN = 1
    private const val SUB_CMD_NFC = 2
    private const val SUB_CMD_FILE_CONTROL = 3
    private const val SUB_CMD_GENERIC = 4
    private const val SUB_CMD_FTN_THUMB = 9
    private const val SUB_CMD_NFC_THUMB = 10

    private const val GENERIC_TYPE_TEXT = 1
    private const val GENERIC_TYPE_WIFI_PHOTO_0X3 = 3
    private const val GENERIC_TYPE_WIFI_PHOTO_0X5 = 5

    private const val FACE_ESCAPE_BYTE: Byte = 0x14

    internal fun isDatalineMessage(raw: CommonMessage): Boolean =
        raw.contentHead.type == MSG_TYPE_DATALINE && raw.contentHead.c2CCommand == C2C_CMD_DATALINE

    internal suspend fun parse(
        client: AcidifyClient<*>,
        raw: CommonMessage,
    ): DatalineMessage? {
        if (!isDatalineMessage(raw)) return null
        val msgContent = raw.messageBody.msgContent
        if (msgContent.isEmpty()) return null

        val body = runCatching { msgContent.pbDecode<DatalineMsgBody>() }.getOrNull() ?: return null
        val rawHeader = body.msgHeader ?: return null

        val srcDevice = resolveDevice(
            terType = rawHeader.srcTerType,
            appId = rawHeader.srcAppId,
            instId = rawHeader.srcInstId,
            client = client,
        )
        val dstDevice = resolveDevice(
            terType = rawHeader.dstTerType,
            appId = rawHeader.dstAppId,
            instId = rawHeader.dstInstId,
            client = client,
        )
        val header = DatalineHeader(
            srcAppId = rawHeader.srcAppId,
            srcInstId = rawHeader.srcInstId,
            dstAppId = rawHeader.dstAppId,
            dstInstId = rawHeader.dstInstId,
            srcTerminalType = rawHeader.srcTerType,
            dstTerminalType = rawHeader.dstTerType,
            srcDevice = srcDevice,
            dstDevice = dstDevice,
        )

        val selfDevice = when (client.capabilities.kind) {
            ProtocolKind.PC -> DatalineDeviceType.PC
            ProtocolKind.ANDROID, ProtocolKind.HARMONY -> DatalineDeviceType.PHONE
        }
        val isSelfSend = srcDevice != DatalineDeviceType.UNKNOWN && srcDevice == selfDevice
        val peerDevice = if (isSelfSend) dstDevice else srcDevice
        val peerUid = peerDevice.virtualUid

        val contentHead = raw.contentHead
        val base = DatalineMessage(
            peerDevice = peerDevice,
            peerUid = peerUid,
            isSelfSend = isSelfSend,
            subCmd = body.subCmd,
            header = header,
            sequence = contentHead.clientSequence,
            clientSequence = contentHead.sequence,
            timestamp = contentHead.time,
            random = contentHead.random,
            messageUid = contentHead.msgUid,
        )

        return when (body.subCmd) {
            SUB_CMD_GENERIC -> decodeGeneric(client, base, body.genericSubCmd)
            SUB_CMD_FTN -> decodeFtn(base, body.ftnNotifies, isThumb = false)
            SUB_CMD_FTN_THUMB -> decodeFtn(base, body.ftnNotifies, isThumb = true)
            SUB_CMD_NFC -> decodeNfc(base, body.nfcNotifies, isThumb = false)
            SUB_CMD_NFC_THUMB -> decodeNfc(base, body.nfcNotifies, isThumb = true)
            SUB_CMD_FILE_CONTROL -> null
            else -> null
        }
    }

    private suspend fun resolveDevice(
        terType: Int,
        appId: Int,
        instId: Int,
        client: AcidifyClient<*>,
    ): DatalineDeviceType {
        DatalineDeviceType.fromTerminalType(terType)
            .takeIf { it != DatalineDeviceType.UNKNOWN }
            ?.let { return it }

        client.dataline.getClientTypeByInstId(instId)?.let { clientType ->
            DatalineDeviceType.fromClientType(clientType)
                .takeIf { it != DatalineDeviceType.UNKNOWN }
                ?.let { return it }
        }

        return DatalineDeviceType.fromAppId(appId)
    }

    private suspend fun decodeGeneric(
        client: AcidifyClient<*>,
        base: DatalineMessage,
        generic: DatalineMsgBody.GenericSubCmd?,
    ): DatalineMessage? {
        if (generic == null) return null
        val textMsg = generic.textMsg ?: return null
        val rawBytes = DatalineContext.concatBytes(textMsg.items.map { it.text })
        return when (generic.type) {
            GENERIC_TYPE_TEXT -> {
                val assembled = if (generic.size > 1) {
                    client.dataline.accumulateTextFragment(
                        sessionId = generic.sessionId,
                        totalSize = generic.size,
                        index = generic.index,
                        chunk = rawBytes,
                    ) ?: return null
                } else {
                    rawBytes
                }
                val segments = decodeTextAndFaces(assembled, client.config.faceDetailProvider)
                if (segments.isEmpty()) return null
                base.copy(
                    sessionId = generic.sessionId,
                    segments = segments,
                )
            }

            GENERIC_TYPE_WIFI_PHOTO_0X3, GENERIC_TYPE_WIFI_PHOTO_0X5 -> {
                val text = rawBytes.decodeToString()
                if (text.isEmpty()) return null
                base.copy(
                    sessionId = generic.sessionId,
                    segments = listOf(IncomingSegment.Text(text)),
                )
            }

            else -> null
        }
    }

    private fun decodeFtn(
        base: DatalineMessage,
        notifies: List<DatalineMsgBody.FtnNotify>,
        isThumb: Boolean,
    ): DatalineMessage? {
        if (notifies.isEmpty()) return null
        val files = notifies.map { item ->
            DatalineFtnFile(
                sessionId = item.sessionId,
                fileName = item.fileName,
                fileId = item.fileIndex,
                fileSize = item.fileLen,
                fileMd5 = item.fileMd5.toHexString(),
                fileKey = item.fileKey.toHexString(),
                isThumb = isThumb,
                groupId = item.groupId,
                groupSize = item.groupSize,
                groupIndex = item.groupCurIndex,
                batchId = item.batchId,
                groupFlag = item.groupFlag,
                actionInfo = item.actionInfo?.toModel(),
            )
        }
        val segments = if (!isThumb) {
            files.map { file ->
                IncomingSegment.File(
                    fileId = file.fileId,
                    fileName = file.fileName,
                    fileSize = file.fileSize,
                    fileHash = file.fileMd5.takeIf { it.isNotEmpty() },
                )
            }
        } else {
            emptyList()
        }
        return base.copy(
            sessionId = files.first().sessionId,
            segments = segments,
            ftnFiles = files,
            isThumb = isThumb,
        )
    }

    private fun decodeNfc(
        base: DatalineMessage,
        notifies: List<DatalineMsgBody.NfcNotify>,
        isThumb: Boolean,
    ): DatalineMessage? {
        if (notifies.isEmpty()) return null
        val files = notifies.map { item ->
            DatalineNfcFile(
                sessionId = item.sessionId,
                fileName = item.fileName,
                fileSize = item.fileLen,
                fileMd5 = item.fileMd5.toHexString(),
                ip = if (item.fixed32Ip != 0) item.fixed32Ip.toIpString() else "",
                port = item.port,
                urlNotify = item.urlNotify.decodeToString(),
                tokenKey = item.tokenKey.toHexString(),
                isThumb = isThumb,
                groupId = item.groupId,
                groupSize = item.groupSize,
                groupIndex = item.groupCurIndex,
                actionInfo = item.actionInfo?.toModel(),
            )
        }
        return base.copy(
            sessionId = files.first().sessionId,
            nfcFiles = files,
            isThumb = isThumb,
        )
    }

    private fun DatalineMsgBody.ActionInfo.toModel(): DatalineActionInfo? {
        if (serviceName.isEmpty() && buf.isEmpty()) return null
        return DatalineActionInfo(
            serviceName = serviceName,
            payloadHex = buf.toHexString(),
        )
    }

    /**
     * Splits raw UTF-8 Dataline text bytes on `0x14 <faceId:uint8>` escapes into
     * [IncomingSegment.Text] and [IncomingSegment.Face] segments (matching NTQQ `DecodeTextMsg`).
     */
    internal suspend fun decodeTextAndFaces(
        bytes: ByteArray,
        faceDetailProvider: FaceDetailProvider? = null,
    ): List<IncomingSegment> {
        if (bytes.isEmpty()) return emptyList()
        val segments = mutableListOf<IncomingSegment>()
        var textStart = 0
        var i = 0
        while (i < bytes.size) {
            if (bytes[i] == FACE_ESCAPE_BYTE && i + 1 < bytes.size) {
                if (i > textStart) {
                    segments += IncomingSegment.Text(bytes.decodeToString(textStart, i))
                }
                val faceId = bytes[i + 1].toInt() and 0xFF
                val summary = faceDetailProvider?.getFaceDetail(faceId.toString())?.qDes.orEmpty()
                segments += IncomingSegment.Face(
                    faceId = faceId,
                    summary = summary,
                    isLarge = false,
                )
                i += 2
                textStart = i
            } else {
                i++
            }
        }
        if (textStart < bytes.size) {
            segments += IncomingSegment.Text(bytes.decodeToString(textStart, bytes.size))
        }
        return segments
    }
}
