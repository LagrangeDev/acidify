package org.ntqqrev.acidify.internal.service.qzone

import org.ntqqrev.acidify.exception.ServiceInternalException
import org.ntqqrev.acidify.internal.proto.qzone.*
import org.ntqqrev.acidify.internal.service.NoInputService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.qzone.*
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.uuid.Uuid

internal sealed class FetchQzoneFeeds(
    method: String,
    private val cursor: QzoneFeedCursor?,
    private val refreshId: String = "",
) : NoInputService<QzoneFeedPage>("QzoneV4Service.trpc.qzone.feeds_reader.FeedsReader.$method") {
    class Friends(cursor: QzoneFeedCursor?) :
        FetchQzoneFeeds("GetFriendFeeds", cursor, cursor?.refreshId ?: Uuid.random().toString())
    class PublicRecom(uin: Long, cursor: QzoneFeedCursor?) :
        FetchQzoneFeeds("GetPublicRecomFeeds", cursor, cursor?.refreshId ?: "${uin}_${Clock.System.now().toEpochMilliseconds()}")
    class MainPage(val hostUin: Long, cursor: QzoneFeedCursor?) :
        FetchQzoneFeeds("GetMainPageFeeds", cursor)

    private val seq = Random.nextLong(1, Int.MAX_VALUE.toLong())
    override val ssoReservedMsgTypeOverride: Int = 0

    override fun build(ctx: ServiceContext, payload: Unit): ByteArray {
        val traceId = if (this is PublicRecom && cursor == null) refreshId else Uuid.random().toString()
        val body = when (this) {
            is MainPage -> MainPageReq(hostUin.toString(), cursor?.attachInfo).pbEncode()
            is Friends, is PublicRecom -> StreamReq(
                ext = if (this is PublicRecom) {
                    StreamReq.Ext(mapOf("refer" to "QZONE_EVENT_RECOMMEND_FEEDS_REFRESH"))
                } else null,
                attachInfo = cursor?.attachInfo,
                refreshId = refreshId,
                feedsMod = 0,
                splitMod = 0,
                enableRecommendTab = this is PublicRecom,
                directType = if (this is Friends) 1 else 0,
            ).pbEncode()
        }
        return QWebReq(
            seq = seq,
            // FeedsReader uses the Qzone module's QUA independently of the SSO client.
            qua = "V1_AND_SQ_9.3.85_16920_YYB_D",
            busiBuff = body,
            traceId = traceId,
            extInfo = mapOf("fc-appid" to "101"),
        ).pbEncode()
    }

    override fun parse(ctx: ServiceContext, payload: ByteArray): QzoneFeedPage {
        val response = payload.pbDecode<QWebRsp>()
        if (response.retCode != 0L) {
            throw ServiceInternalException(this, response.retCode.toInt(), response.errMsg.decodeToString())
        }
        check(response.seq == seq) { "QWeb sequence mismatch" }
        check(response.busiBuff.isNotEmpty()) { "Missing QWeb response body" }
        val page = response.busiBuff.pbDecode<FeedsRsp>()
        return QzoneFeedPage(
            feeds = page.feeds.mapNotNull { it.feed?.takeIf { feed -> feed.base.unionId.advId == null }?.toModel() },
            nextCursor = if (page.hasMore && page.attachInfo.isNotEmpty() && page.attachInfo != cursor?.attachInfo) {
                QzoneFeedCursor(page.attachInfo, refreshId.ifEmpty { null })
            } else null,
        )
    }
}

private fun User?.toModel(): QzoneUser =
    QzoneUser(this?.uin?.toLongOrNull() ?: 0L, this?.uid.orEmpty(), this?.nick.orEmpty())

private fun ContentPart.toModel(): QzoneContentPart =
    QzoneContentPart(type, content, name, url, uin.toLongOrNull() ?: 0L)

private fun MediaItem.toModel(): QzoneMedia {
    val picture = video?.cover ?: image
    val images = (picture?.urls.orEmpty().mapNotNull { it.url } + listOfNotNull(picture?.defaultUrl))
        .filter { it.url.isNotBlank() }
        .distinctBy { it.url }
        .map { QzoneImage(it.url, it.width, it.height) }
    return QzoneMedia(
        images = images,
        isVideo = video != null,
        videoUrl = video?.url.orEmpty().ifEmpty { video?.urls?.firstOrNull()?.url?.url.orEmpty() },
        duration = video?.duration ?: 0,
    )
}

private fun Comment.toModel(): QzoneComment = QzoneComment(
    id = id,
    author = user.toModel(),
    content = content.map { it.toModel() },
    time = time,
    replyTo = null,
    replies = replies.map {
        QzoneComment(
            id = it.id,
            author = it.user.toModel(),
            content = it.content.map { part -> part.toModel() },
            time = it.time,
            replyTo = it.target?.toModel(),
            replies = emptyList(),
        )
    },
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
    media = media?.items.orEmpty().ifEmpty {
        listOfNotNull(media?.albumCover?.let { MediaItem(image = it) })
    }.map { it.toModel() },
    origin = origin?.let { Feed(it.base, it.user, it.title, it.summary, it.media).toModel() },
    likeCount = likes?.count ?: 0,
    liked = likes?.liked ?: false,
    likes = likes?.users.orEmpty().mapNotNull { it.user?.toModel() },
    commentCount = comments?.count ?: 0,
    comments = comments?.comments.orEmpty().map { it.toModel() },
)
