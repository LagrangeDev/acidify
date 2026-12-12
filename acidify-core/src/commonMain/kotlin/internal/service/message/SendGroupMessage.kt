package org.ntqqrev.acidify.internal.service.message

import org.ntqqrev.acidify.exception.MessageSendException
import org.ntqqrev.acidify.internal.proto.message.*
import org.ntqqrev.acidify.internal.proto.message.action.PbSendMsgReq
import org.ntqqrev.acidify.internal.proto.message.action.PbSendMsgResp
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.message.SendMessageResult

internal object SendGroupMessage : Service<SendGroupMessage.Req, SendMessageResult>("MessageSvc.PbSendMsg") {
    class Req(
        val groupUin: Long,
        val elems: List<Elem>,
        val clientSequence: Long,
        val random: Int,
    )

    override fun build(ctx: ServiceContext, payload: Req): ByteArray {
        return PbSendMsgReq(
            routingHead = SendRoutingHead(
                group = SendRoutingHead.Grp(
                    groupUin = payload.groupUin,
                )
            ),
            contentHead = SendContentHead(pkgNum = 1),
            messageBody = MessageBody(
                richText = RichText(elems = payload.elems)
            ),
            clientSequence = payload.clientSequence,
            random = payload.random,
        ).pbEncode()
    }

    override fun parse(ctx: ServiceContext, payload: ByteArray): SendMessageResult {
        val resp = payload.pbDecode<PbSendMsgResp>()
        if (resp.result != 0) {
            throw MessageSendException(resp.result, resp.errMsg)
        }
        return SendMessageResult(
            sequence = resp.sequence,
            sendTime = resp.sendTime,
        )
    }
}
