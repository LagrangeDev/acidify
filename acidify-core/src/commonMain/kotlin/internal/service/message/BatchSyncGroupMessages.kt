package org.ntqqrev.acidify.internal.service.message

import org.ntqqrev.acidify.exception.ServiceInternalException
import org.ntqqrev.acidify.internal.proto.message.action.SsoSyncGroupMsgReq
import org.ntqqrev.acidify.internal.proto.message.action.SsoSyncGroupMsgResp
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object BatchSyncGroupMessages :
    Service<BatchSyncGroupMessages.Req, SsoSyncGroupMsgResp>("trpc.msg.register_proxy.RegisterProxy.SsoSyncGroupMsg") {
    class Req(
        val items: List<SsoSyncGroupMsgReq.Item>,
        val reqRandom: Int,
        val syncSource: Int = 1,
    )

    override fun build(ctx: ServiceContext, payload: Req): ByteArray {
        return SsoSyncGroupMsgReq(
            items = payload.items,
            reqRandom = payload.reqRandom,
            syncSource = payload.syncSource,
        ).pbEncode()
    }

    override fun parse(ctx: ServiceContext, payload: ByteArray): SsoSyncGroupMsgResp {
        val resp = payload.pbDecode<SsoSyncGroupMsgResp>()
        if (resp.result != 0) {
            throw ServiceInternalException(this, resp.result, resp.errMsg)
        }
        return resp
    }
}
