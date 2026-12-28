package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.exception.ServiceInternalException
import org.ntqqrev.acidify.internal.proto.misc.MarketEmoticonRequest
import org.ntqqrev.acidify.internal.proto.misc.MarketEmoticonResponse
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object FetchMarketFaceKeys :
    Service<FetchMarketFaceKeys.Req, List<String>>("BQMallSvc.TabOpReq") {

    internal data class Req(
        val emojiPackageId: Int,
        val emojiIds: List<String>,
        val businessId: Int = 0,
    )

    override fun build(ctx: ServiceContext, payload: Req): ByteArray = MarketEmoticonRequest(
        subCmd = 3,
        uin = ctx.uin,
        fetchKeyReq = MarketEmoticonRequest.SubCmd0x3ReqFetchBq(
            tabId = payload.emojiPackageId,
            strIds = payload.emojiIds,
        ),
        platId = ctx.marketEmoticonPlatId(),
        appVersion = ctx.appInfo.currentVersion,
        businessId = payload.businessId,
    ).pbEncode()

    override fun parse(ctx: ServiceContext, payload: ByteArray): List<String> {
        val resp = payload.pbDecode<MarketEmoticonResponse>()
        if (resp.result != 0) {
            throw ServiceInternalException(this, resp.result, "")
        }
        return resp.fetchKeyRsp.keys
    }
}
