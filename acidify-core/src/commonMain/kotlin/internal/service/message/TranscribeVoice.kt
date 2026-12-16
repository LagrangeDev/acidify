package org.ntqqrev.acidify.internal.service.message

import org.ntqqrev.acidify.exception.ServiceInternalException
import org.ntqqrev.acidify.internal.proto.message.action.PttTransReq
import org.ntqqrev.acidify.internal.proto.message.action.PttTransResp
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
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
    )

    override fun build(ctx: ServiceContext, payload: Req): ByteArray {
        val message = payload.message
        val record = payload.record
        val info = requireNotNull(record.fileInfo) { "Missing recording metadata" }
        val md5 = info.fileHash.lowercase()
        require(md5.length == 32 && md5.all { it in '0'..'9' || it in 'a'..'f' }) {
            "Invalid recording MD5"
        }
        return when (val peer = message.peer) {
            is Peer.Group -> PttTransReq(
                type = 1,
                group = PttTransReq.Group(
                    msgId = payload.msgId,
                    senderUin = message.senderUin,
                    groupUin = peer.uin,
                    fileId = message.raw?.messageBody?.richText?.ptt?.fileId ?: 0,
                    md5 = md5,
                    duration = record.duration,
                    size = info.fileSize,
                    format = info.type.voiceFormat,
                    uuid = record.fileId,
                ),
            )

            is Peer.Friend -> PttTransReq(
                type = 2,
                c2c = PttTransReq.C2C(
                    msgId = payload.msgId,
                    senderUin = message.senderUin,
                    receiverUin = if (message.senderUin == ctx.uin) peer.uin else ctx.uin,
                    uuid = record.fileId,
                    duration = record.duration,
                    size = info.fileSize,
                    format = info.type.voiceFormat,
                    md5 = md5,
                ),
            )

            is Peer.Temp -> throw IllegalArgumentException("Unsupported message scene: TEMP")
        }.pbEncode()
    }

    override fun parse(ctx: ServiceContext, payload: ByteArray): String {
        val response = payload.pbDecode<PttTransResp>()
        val code = if (this == Group) response.group?.errorCode else response.c2c?.errorCode
        if (code != null && code != 0) {
            throw ServiceInternalException(this, code, "Voice transcription failed")
        }
        return (if (this == Group) response.group?.text else response.c2c?.text).orEmpty()
    }
}
