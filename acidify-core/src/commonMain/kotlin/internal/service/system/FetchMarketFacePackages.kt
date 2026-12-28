package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.exception.ServiceInternalException
import org.ntqqrev.acidify.internal.proto.misc.MarketEmoticonRequest
import org.ntqqrev.acidify.internal.proto.misc.MarketEmoticonResponse
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.face.MarketFacePackage
import org.ntqqrev.acidify.model.face.MarketFaceTabType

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
        val packages: List<MarketFacePackage>,
    )

    override fun build(ctx: ServiceContext, payload: Req): ByteArray = MarketEmoticonRequest(
        subCmd = 2,
        uin = ctx.uin,
        fetchTabReq = MarketEmoticonRequest.SubCmd0x2ReqFetchTab(
            timeStamp = payload.timeStamp,
            segmentFlag = payload.segmentFlag,
        ),
        platId = ctx.marketEmoticonPlatId(),
        appVersion = ctx.appInfo.currentVersion,
        businessId = payload.businessId,
    ).pbEncode()

    override fun parse(ctx: ServiceContext, payload: ByteArray): Resp {
        val resp = payload.pbDecode<MarketEmoticonResponse>()
        if (resp.result != 0) {
            throw ServiceInternalException(this, resp.result, "")
        }

        val tabRsp = resp.fetchTabRsp
        val packages = if (tabRsp.emojiNewTabs.isNotEmpty()) {
            tabRsp.emojiNewTabs.map { tab ->
                MarketFacePackage(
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

    private fun MarketEmoticonResponse.TabInfo.toPackage(defaultType: MarketFaceTabType) = MarketFacePackage(
        emojiPackageId = tabId,
        name = tabName,
        expireTime = expireTime.toUInt().toLong(),
        flags = flags,
        wordingId = wordingId,
        tabType = if (tabType == 0) defaultType else MarketFaceTabType.from(tabType),
        isHide = false,
    )
}

internal fun ServiceContext.marketEmoticonPlatId(): Int = when (appInfo.os.lowercase()) {
    "android" -> 109
    "ios" -> 110
    "windows" -> 1024
    "mac", "macos" -> 110
    "linux" -> 1031
    else -> 109
}
