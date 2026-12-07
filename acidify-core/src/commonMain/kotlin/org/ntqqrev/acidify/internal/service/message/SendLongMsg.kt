package org.ntqqrev.acidify.internal.service.message

import org.ntqqrev.acidify.internal.AbstractClient
import org.ntqqrev.acidify.internal.proto.message.CommonMessage
import org.ntqqrev.acidify.internal.proto.message.action.*
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.util.gzipCompress
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.message.MessageScene

internal object SendLongMsg :
    Service<SendLongMsg.Req, String>("trpc.group.long_msg_interface.MsgService.SsoSendLongMsg") {
    class Req(
        val scene: MessageScene,
        val peerUin: Long,
        val peerUid: String,
        val messages: List<CommonMessage>,
        val nestedForwardTrace: Map<String, List<CommonMessage>>
    )

    override fun build(client: AbstractClient, payload: Req): ByteArray {
        val content = PbMultiMsgTransmit(
            items = buildList {
                add(
                    PbMultiMsgItem(
                        fileName = "MultiMsg",
                        buffer = PbMultiMsgNew(msg = payload.messages),
                    )
                )
                addAll(payload.nestedForwardTrace.map { (key, value) ->
                    PbMultiMsgItem(
                        fileName = key,
                        buffer = PbMultiMsgNew(msg = value),
                    )
                })
            }
        )

        val compressedContent = gzipCompress(content.pbEncode())

        val longMsg = LongMsgInterfaceReq(
            sendReq = LongMsgSendReq(
                msgType = if (payload.scene == MessageScene.FRIEND) 1 else 3,
                peerInfo = LongMsgPeerInfo(peerUid = payload.peerUid),
                groupUin = if (payload.scene == MessageScene.GROUP) payload.peerUin else null,
                payload = compressedContent,
            ),
            attr = LongMsgAttr.fromClient(client, subCmd = 4),
        )

        return longMsg.pbEncode()
    }

    override fun parse(client: AbstractClient, payload: ByteArray): String {
        val rsp = payload.pbDecode<LongMsgInterfaceResp>()
        return rsp.sendResp?.resId
            ?: throw IllegalStateException("No resId in LongMsgInterfaceResp")
    }
}
