package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.AbstractClient
import org.ntqqrev.acidify.internal.proto.system.InfoSyncReq
import org.ntqqrev.acidify.internal.proto.system.InfoSyncResp
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.util.checkRetCode
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object SendInfoSync :
    Service<SendInfoSync.Req, InfoSyncResp>("trpc.msg.register_proxy.RegisterProxy.SsoInfoSync") {
    class Req(
        val syncFlag: Long,
        val reqRandom: Int,
        val groupLastMsgTime: Long,
        val c2cMsgCookie: ByteArray,
        val c2cLastMsgTime: Long,
        val lastC2cMsgCookie: ByteArray,
        val syncScene: Long? = null,
    )

    override fun build(client: AbstractClient, payload: Req): ByteArray {
        return InfoSyncReq(
            syncFlag = payload.syncFlag,
            reqRandom = payload.reqRandom,
            curActiveStatus = 2,
            groupLastMsgTime = payload.groupLastMsgTime,
            c2cSyncInfo = InfoSyncReq.C2CSyncInfo(
                c2cMsgCookie = payload.c2cMsgCookie,
                c2cLastMsgTime = payload.c2cLastMsgTime,
                lastC2cMsgCookie = payload.lastC2cMsgCookie,
            ),
            normalConfig = InfoSyncReq.NormalConfig(
                intCfg = mapOf(
                    46 to 0,
                    283 to 0,
                )
            ),
            appState = InfoSyncReq.CurAppState(
                isDelayRequest = 0,
                appStatus = 1,
                silenceStatus = 0,
            ),
            syncScene = payload.syncScene,
        ).pbEncode()
    }

    override fun parse(client: AbstractClient, payload: ByteArray): InfoSyncResp {
        val resp = payload.pbDecode<InfoSyncResp>()
        checkRetCode(resp.result, resp.errMsg)
        return resp
    }
}
