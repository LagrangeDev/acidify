package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.AbstractClient
import org.ntqqrev.acidify.internal.proto.misc.MarketEmoticonRequest
import org.ntqqrev.acidify.internal.proto.misc.MarketEmoticonResponse
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.util.checkRetCode
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object FetchMarketFaceKeys :
    Service<FetchMarketFaceKeys.Req, List<String>>("BQMallSvc.TabOpReq") {

    internal data class Req(
        val emojiPackageId: Int,
        val emojiIds: List<String>,
        val businessId: Int = 0,
    )

    override fun build(client: AbstractClient, payload: Req): ByteArray = MarketEmoticonRequest(
        subCmd = 3,
        uin = client.uin,
        fetchKeyReq = MarketEmoticonRequest.Cmd0x3ReqFetch(
            tabId = payload.emojiPackageId,
            strIds = payload.emojiIds,
        ),
        platId = client.marketEmoticonPlatId(),
        appVersion = client.currentVersion,
        businessId = payload.businessId,
    ).pbEncode()

    override fun parse(client: AbstractClient, payload: ByteArray): List<String> {
        val resp = payload.pbDecode<MarketEmoticonResponse>()
        checkRetCode(resp.result)
        return resp.fetchKeyRsp.keys
    }
}
