package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.AbstractClient
import org.ntqqrev.acidify.internal.proto.misc.MarketEmoticonRequest
import org.ntqqrev.acidify.internal.proto.misc.MarketEmoticonResponse
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.util.checkRetCode
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.struct.BotMarketFacePackage
import org.ntqqrev.acidify.struct.MarketFaceTabType

internal object FetchMarketFacePackages :
    Service<FetchMarketFacePackages.Req, FetchMarketFacePackages.Resp>("BQMallSvc.TabOpReq") {

    internal data class Req(
        val timeStamp: Int = 0,
        val segmentFlag: Int = 0,
        val businessId: Int = 0,
    )

    internal data class Resp(
        val timeStamp: Long,
        val segmentFlag: Int,
        val packages: List<BotMarketFacePackage>,
    )

    override fun build(client: AbstractClient, payload: Req): ByteArray = MarketEmoticonRequest(
        subCmd = 2,
        uin = client.uin,
        fetchTabReq = MarketEmoticonRequest.Cmd0x2ReqFetchTab(
            timeStamp = payload.timeStamp,
            segmentFlag = payload.segmentFlag,
        ),
        platId = client.marketEmoticonPlatId(),
        appVersion = client.currentVersion,
        businessId = payload.businessId,
    ).pbEncode()

    override fun parse(client: AbstractClient, payload: ByteArray): Resp {
        val resp = payload.pbDecode<MarketEmoticonResponse>()
        checkRetCode(resp.result)

        val tabRsp = resp.fetchTabRsp
        val packages = if (tabRsp.emojiNewTabs.isNotEmpty()) {
            tabRsp.emojiNewTabs.map { tab ->
                BotMarketFacePackage(
                    emojiPackageId = tab.tabId,
                    name = tab.tabName,
                    expireTime = tab.expireTime.toUInt().toLong(),
                    flags = tab.flags,
                    wordingId = tab.wordingId,
                    tabType = MarketFaceTabType.from(tab.tabType),
                    isHide = tab.isHide,
                )
            }
        } else {
            buildList {
                tabRsp.ordinaryTabs.mapTo(this) { it.toPackage(MarketFaceTabType.NORMAL) }
                tabRsp.magicTabs.mapTo(this) { it.toPackage(MarketFaceTabType.MAGIC) }
                tabRsp.smallTabs.mapTo(this) { it.toPackage(MarketFaceTabType.SMALL) }
            }
        }

        return Resp(
            timeStamp = tabRsp.timeStamp.toUInt().toLong(),
            segmentFlag = tabRsp.segmentFlag,
            packages = packages,
        )
    }

    private fun MarketEmoticonResponse.TabInfo.toPackage(defaultType: MarketFaceTabType) = BotMarketFacePackage(
        emojiPackageId = tabId,
        name = tabName,
        expireTime = expireTime.toUInt().toLong(),
        flags = flags,
        wordingId = wordingId,
        tabType = if (tabType == 0) defaultType else MarketFaceTabType.from(tabType),
        isHide = false,
    )
}

internal fun AbstractClient.marketEmoticonPlatId(): Int = when (os.lowercase()) {
    "android" -> 109
    "ios" -> 110
    "windows" -> 1024
    "mac", "macos" -> 110
    "linux" -> 1031
    else -> 109
}
