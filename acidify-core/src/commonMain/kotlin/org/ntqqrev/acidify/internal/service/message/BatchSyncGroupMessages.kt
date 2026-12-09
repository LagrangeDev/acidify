package org.ntqqrev.acidify.internal.service.message

import org.ntqqrev.acidify.internal.AbstractClient
import org.ntqqrev.acidify.internal.proto.message.action.SsoSyncGroupMsgReq
import org.ntqqrev.acidify.internal.proto.message.action.SsoSyncGroupMsgResp
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.util.checkRetCode
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object BatchSyncGroupMessages :
    Service<BatchSyncGroupMessages.Req, SsoSyncGroupMsgResp>("trpc.msg.register_proxy.RegisterProxy.SsoSyncGroupMsg") {
    class Req(
        val items: List<SsoSyncGroupMsgReq.Item>,
        val reqRandom: Int,
        val syncSource: Int = 1,
    )

    override fun build(client: AbstractClient, payload: Req): ByteArray {
        return SsoSyncGroupMsgReq(
            items = payload.items,
            reqRandom = payload.reqRandom,
            syncSource = payload.syncSource,
        ).pbEncode()
    }

    override fun parse(client: AbstractClient, payload: ByteArray): SsoSyncGroupMsgResp {
        val resp = payload.pbDecode<SsoSyncGroupMsgResp>()
        checkRetCode(resp.result, resp.errMsg)
        return resp
    }
}
