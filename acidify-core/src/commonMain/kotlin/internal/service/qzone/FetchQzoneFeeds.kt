package org.ntqqrev.acidify.internal.service.qzone

import org.ntqqrev.acidify.internal.proto.qzone.FeedsRsp
import org.ntqqrev.acidify.internal.proto.qzone.MainPageReq
import org.ntqqrev.acidify.internal.proto.qzone.StreamReq
import org.ntqqrev.acidify.internal.qzone.isAdvertisement
import org.ntqqrev.acidify.internal.qzone.toModel
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.qzone.QzoneFeed

internal abstract class FetchQzoneFeeds<T>(
    method: String,
) : QzoneQWebService<T, FetchQzoneFeeds.Resp>(
    "QzoneV4Service.trpc.qzone.feeds_reader.FeedsReader.$method",
) {
    class Resp(
        val feeds: List<QzoneFeed>,
        val nextAttachInfo: String?,
    )

    override fun parseQWeb(ctx: ServiceContext, payload: ByteArray): Resp {
        val page = payload.pbDecode<FeedsRsp>()
        val feeds = page.feeds.mapNotNull { item ->
            item.feed
                ?.takeIf { !it.isAdvertisement() }
                ?.toModel()
        }
        return Resp(
            feeds = feeds,
            nextAttachInfo = page.attachInfo.takeIf { page.hasMore && it.isNotEmpty() },
        )
    }

    object Friends : FetchQzoneFeeds<Friends.Req>("GetFriendFeeds") {
        class Req(
            val attachInfo: String?,
            val refreshId: String,
        )

        override fun buildQWeb(ctx: ServiceContext, payload: Req): ByteArray = StreamReq(
            ext = null,
            attachInfo = payload.attachInfo,
            refreshId = payload.refreshId,
            feedsMod = 0,
            splitMod = 0,
            enableRecommendTab = false,
            directType = 1,
        ).pbEncode()
    }

    object PublicRecom : FetchQzoneFeeds<PublicRecom.Req>("GetPublicRecomFeeds") {
        class Req(
            val attachInfo: String?,
            val refreshId: String,
        )

        override fun traceId(ctx: ServiceContext, payload: Req): String =
            if (payload.attachInfo == null) payload.refreshId else super.traceId(ctx, payload)

        override fun buildQWeb(ctx: ServiceContext, payload: Req): ByteArray = StreamReq(
            ext = StreamReq.StCommonExt(
                mapInfo = mapOf("refer" to "QZONE_EVENT_RECOMMEND_FEEDS_REFRESH"),
            ),
            attachInfo = payload.attachInfo,
            refreshId = payload.refreshId,
            feedsMod = 0,
            splitMod = 0,
            enableRecommendTab = true,
            directType = 0,
        ).pbEncode()
    }

    object MainPage : FetchQzoneFeeds<MainPage.Req>("GetMainPageFeeds") {
        class Req(
            val hostUin: Long,
            val attachInfo: String?,
        )

        override fun buildQWeb(ctx: ServiceContext, payload: Req): ByteArray = MainPageReq(
            hostUin = payload.hostUin.toString(),
            attachInfo = payload.attachInfo,
        ).pbEncode()
    }
}
