package org.ntqqrev.acidify.internal.service.qzone

import org.ntqqrev.acidify.exception.ServiceInternalException
import org.ntqqrev.acidify.internal.proto.qzone.*
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.qzone.*
import kotlin.uuid.Uuid

internal abstract class FetchQzoneFeeds<T>(
    method: String,
) : Service<T, FetchQzoneFeeds.Resp>(
    "QzoneV4Service.trpc.qzone.feeds_reader.FeedsReader.$method",
) {
    class Resp(
        val seq: Long,
        val feeds: List<QzoneFeed>,
        val attachInfo: String,
        val hasMore: Boolean,
    )

    override val ssoReservedMsgTypeOverride: Int = 0

    protected fun buildQWebReq(
        seq: Long,
        busiBuff: ByteArray,
        traceId: String = Uuid.random().toString(),
    ): ByteArray = QWebReq(
        seq = seq,
        // FeedsReader uses the Qzone module's QUA independently of the SSO client.
        qua = "V1_AND_SQ_9.3.85_16920_YYB_D",
        busiBuff = busiBuff,
        traceId = traceId,
        extInfo = mapOf("fc-appid" to "101"),
    ).pbEncode()

    override fun parse(ctx: ServiceContext, payload: ByteArray): Resp {
        val response = payload.pbDecode<QWebRsp>()
        if (response.retCode != 0L) {
            throw ServiceInternalException(
                service = this,
                retCode = response.retCode.toInt(),
                retMsg = response.errMsg.decodeToString(),
            )
        }
        check(response.busiBuff.isNotEmpty()) { "Missing QWeb response body" }
        val page = response.busiBuff.pbDecode<FeedsRsp>()
        val feeds = page.feeds.mapNotNull { item ->
            item.feed
                ?.takeIf { feed -> feed.base.unionId.advId == null }
                ?.toModel()
        }
        return Resp(
            seq = response.seq,
            feeds = feeds,
            attachInfo = page.attachInfo,
            hasMore = page.hasMore,
        )
    }

    object Friends : FetchQzoneFeeds<Friends.Req>("GetFriendFeeds") {
        class Req(
            val seq: Long,
            val attachInfo: String?,
            val refreshId: String,
        )

        override fun build(ctx: ServiceContext, payload: Req): ByteArray = buildQWebReq(
            seq = payload.seq,
            busiBuff = StreamReq(
                ext = null,
                attachInfo = payload.attachInfo,
                refreshId = payload.refreshId,
                feedsMod = 0,
                splitMod = 0,
                enableRecommendTab = false,
                directType = 1,
            ).pbEncode(),
        )
    }

    object PublicRecom : FetchQzoneFeeds<PublicRecom.Req>("GetPublicRecomFeeds") {
        class Req(
            val seq: Long,
            val attachInfo: String?,
            val refreshId: String,
        )

        override fun build(ctx: ServiceContext, payload: Req): ByteArray = buildQWebReq(
            seq = payload.seq,
            busiBuff = StreamReq(
                ext = StreamReq.Ext(
                    mapInfo = mapOf("refer" to "QZONE_EVENT_RECOMMEND_FEEDS_REFRESH"),
                ),
                attachInfo = payload.attachInfo,
                refreshId = payload.refreshId,
                feedsMod = 0,
                splitMod = 0,
                enableRecommendTab = true,
                directType = 0,
            ).pbEncode(),
            traceId = if (payload.attachInfo == null) {
                payload.refreshId
            } else {
                Uuid.random().toString()
            },
        )
    }

    object MainPage : FetchQzoneFeeds<MainPage.Req>("GetMainPageFeeds") {
        class Req(
            val seq: Long,
            val hostUin: Long,
            val attachInfo: String?,
        )

        override fun build(ctx: ServiceContext, payload: Req): ByteArray = buildQWebReq(
            seq = payload.seq,
            busiBuff = MainPageReq(
                hostUin = payload.hostUin.toString(),
                attachInfo = payload.attachInfo,
            ).pbEncode(),
        )
    }
}

private fun User?.toModel(): QzoneUser = QzoneUser(
    uin = this?.uin?.toLongOrNull() ?: 0L,
    uid = this?.uid.orEmpty(),
    nickname = this?.nick.orEmpty(),
)

private fun ContentPart.toModel(): QzoneContentPart = QzoneContentPart(
    type = type,
    content = content,
    name = name,
    url = url,
    uin = uin.toLongOrNull() ?: 0L,
)

private fun Feed.toModel(): QzoneFeed = QzoneFeed(
    feedId = base.unionId.feedId.ifEmpty { base.feedId },
    ugcId = base.unionId.ugcId,
    ufKey = base.unionId.ufKey,
    appId = base.appId,
    time = base.time,
    author = user?.user.toModel(),
    title = title?.parts.orEmpty().map { it.toModel() },
    summary = summary?.parts.orEmpty().map { it.toModel() },
    media = media?.items.orEmpty()
        .ifEmpty {
            listOfNotNull(media?.albumCover?.let { MediaItem(image = it) })
        }
        .map {
            val picture = it.video?.cover ?: it.image
            val specUrls = picture?.urls.orEmpty().mapNotNull { it.url }
            val defaultUrls = listOfNotNull(picture?.defaultUrl)
            val images = (specUrls + defaultUrls)
                .filter { it.url.isNotBlank() }
                .distinctBy { it.url }
                .map {
                    QzoneImage(
                        url = it.url,
                        width = it.width,
                        height = it.height,
                    )
                }
            val videoUrl = it.video?.url.orEmpty().ifEmpty {
                it.video?.urls?.firstOrNull()?.url?.url.orEmpty()
            }
            QzoneMedia(
                images = images,
                isVideo = it.video != null,
                videoUrl = videoUrl,
                duration = it.video?.duration ?: 0,
            )
        },
    origin = origin?.let {
        Feed(
            base = it.base,
            user = it.user,
            title = it.title,
            summary = it.summary,
            media = it.media,
        ).toModel()
    },
    likeCount = likes?.count ?: 0,
    liked = likes?.liked ?: false,
    likes = likes?.users.orEmpty().mapNotNull { it.user?.toModel() },
    commentCount = comments?.count ?: 0,
    comments = comments?.comments.orEmpty().map {
        QzoneComment(
            id = it.id,
            author = it.user.toModel(),
            content = it.content.map { it.toModel() },
            time = it.time,
            replyTo = null,
            replies = it.replies.map { reply ->
                QzoneComment(
                    id = reply.id,
                    author = reply.user.toModel(),
                    content = reply.content.map { part -> part.toModel() },
                    time = reply.time,
                    replyTo = reply.target?.toModel(),
                    replies = emptyList(),
                )
            },
        )
    },
)
