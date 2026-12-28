package org.ntqqrev.acidify.internal.service.message

import org.ntqqrev.acidify.exception.ServiceInternalException
import org.ntqqrev.acidify.internal.proto.message.action.PttTransReq
import org.ntqqrev.acidify.internal.proto.message.action.PttTransResp
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.decodeFileIdOrNull
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.Peer
import org.ntqqrev.acidify.model.message.IncomingMessage
import org.ntqqrev.acidify.model.message.IncomingSegment

internal sealed class TranscribeVoice(cmd: String) : Service<TranscribeVoice.Req, String>(cmd) {
    object Group : TranscribeVoice("pttTrans.TransGroupPttReq")
    object Friend : TranscribeVoice("pttTrans.TransC2CPttReq")

    class Req(
        val message: IncomingMessage,
        val record: IncomingSegment.Record,
        val msgId: Long,
        val aiVoice: Boolean = false,
    )

    override fun build(ctx: ServiceContext, payload: Req): ByteArray {
        val message = payload.message
        val record = payload.record
        val info = requireNotNull(record.fileInfo) { "Missing recording metadata" }
        val md5 = info.fileHash.lowercase()
        val decodedFileId = decodeFileIdOrNull(record.fileId)
        val isNtv2 = if (decodedFileId != null && decodedFileId.appId != 0) 1 else 0
        val storeId = if (isNtv2 != 0) decodedFileId!!.storeId else 0
        val legacyPtt = message.raw?.messageBody?.richText?.ptt

        return when (val peer = message.peer) {
            is Peer.Group -> {
                require(isValidMd5Hex(md5)) { "Invalid recording MD5" }
                PttTransReq(
                    type = 1,
                    group = PttTransReq.TransGroupPttReq(
                        sessionId = payload.msgId,
                        senderUin = message.senderUin,
                        groupUin = peer.uin,
                        fileId = (legacyPtt?.fileId ?: 0L).toInt(),
                        md5 = md5,
                        duration = record.duration,
                        size = info.fileSize,
                        format = info.type.voiceFormat,
                        uuid = record.fileId,
                        eventType = 0,
                        pttBizType = if (payload.aiVoice) AI_VOICE_BIZ_TYPE else null,
                    ),
                    isNtv2 = isNtv2,
                    storeId = storeId,
                    pttVersion = 0,
                )
            }

            is Peer.Friend, is Peer.Temp -> {
                require(record.fileId.isNotBlank()) { "C2C recording UUID is empty" }
                if (md5.isNotEmpty()) {
                    require(isValidMd5Hex(md5)) { "Invalid recording MD5" }
                }
                PttTransReq(
                    type = 2,
                    c2c = PttTransReq.TransC2CPttReq(
                        sessionId = payload.msgId,
                        senderUin = message.senderUin,
                        receiverUin = if (message.senderUin == ctx.uin) peer.uin else ctx.uin,
                        uuid = record.fileId,
                        duration = record.duration,
                        size = info.fileSize,
                        format = info.type.voiceFormat,
                        eventType = 0,
                        md5 = md5,
                    ),
                    isNtv2 = isNtv2,
                    storeId = storeId,
                    pttVersion = 0,
                )
            }
        }.pbEncode()
    }

    override fun parse(ctx: ServiceContext, payload: ByteArray): String {
        val response = payload.pbDecode<PttTransResp>()
        val expectedSubCmd = if (this == Group) 1 else 2
        if (response.subCmd != 0 && response.subCmd != expectedSubCmd) {
            throw ServiceInternalException(
                this,
                -1,
                "Unexpected voice transcription sub_cmd=${response.subCmd}, expected=$expectedSubCmd",
            )
        }
        val (errorCode, text) = if (this == Group) {
            val group = response.group
                ?: throw ServiceInternalException(this, -1, "Missing group voice transcription response")
            group.errorCode to group.text
        } else {
            val c2c = response.c2c
                ?: throw ServiceInternalException(this, -1, "Missing C2C voice transcription response")
            c2c.errorCode to c2c.text
        }
        if (errorCode != 0) {
            throw ServiceInternalException(this, errorCode, "Voice transcription failed")
        }
        return text
    }

    companion object {
        private const val AI_VOICE_BIZ_TYPE = 2

        private fun isValidMd5Hex(md5: String): Boolean =
            md5.length == 32 && md5.all { it in '0'..'9' || it in 'a'..'f' }
    }
}
