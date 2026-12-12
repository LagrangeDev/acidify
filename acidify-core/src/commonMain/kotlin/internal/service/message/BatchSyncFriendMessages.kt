package org.ntqqrev.acidify.internal.service.message

import org.ntqqrev.acidify.exception.ServiceInternalException
import org.ntqqrev.acidify.internal.proto.message.action.SsoBatchGetC2cMsgReq
import org.ntqqrev.acidify.internal.proto.message.action.SsoBatchGetC2cMsgResp
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object BatchSyncFriendMessages :
    Service<BatchSyncFriendMessages.Req, SsoBatchGetC2cMsgResp>("trpc.msg.register_proxy.RegisterProxy.SsoBatchGetC2cMsg") {
    class Req(
        val items: List<SsoBatchGetC2cMsgReq.Item>,
        val reqRandom: Int,
    )

    override fun build(ctx: ServiceContext, payload: Req): ByteArray {
        return SsoBatchGetC2cMsgReq(
            items = payload.items,
            reqRandom = payload.reqRandom,
        ).pbEncode()
    }

    override fun parse(ctx: ServiceContext, payload: ByteArray): SsoBatchGetC2cMsgResp {
        val resp = payload.pbDecode<SsoBatchGetC2cMsgResp>()
        if (resp.result != 0) {
            throw ServiceInternalException(this, resp.result, resp.errMsg)
        }
        return resp
    }
}
