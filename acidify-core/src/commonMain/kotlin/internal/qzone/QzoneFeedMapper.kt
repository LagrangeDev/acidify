package org.ntqqrev.acidify.internal.qzone

import org.ntqqrev.acidify.internal.proto.qzone.*
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.qzone.*

internal fun FeedBase.decodeUnionId(): FeedUnionId =
    if (rawUnionId.isNotEmpty()) rawUnionId.pbDecode() else FeedUnionId()

internal fun Feed.isAdvertisement(): Boolean = base.decodeUnionId().advId != null

internal fun QzoneUser.toProto(): User = User(
    uid = uid,
    nick = nickname,
    uin = uin.takeIf { it != 0L }?.toString().orEmpty(),
)

internal fun QzoneFeed.Ref.unionIdBytes(): ByteArray? = when {
    !rawUnionId.isNullOrEmpty() -> rawUnionId.hexToByteArray()
    ufKey.isNotEmpty() || ugcId.isNotEmpty() || feedId.isNotEmpty() -> FeedUnionId(
        ufKey = ufKey,
        ugcId = ugcId,
        feedId = feedId,
    ).pbEncode()

    else -> null
}

internal fun QzoneFeed.Ref.transferBytes(): ByteArray? =
    cellFeedTransfer?.takeIf { it.isNotEmpty() }?.hexToByteArray()

internal fun QzoneComment.Ref.toProto(): Comment = Comment(
    id = id,
    user = author?.toProto(),
    time = time,
    clientKey = clientKey,
)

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

internal fun Reply.toModel(): QzoneComment = QzoneComment(
    id = id,
    author = user.toModel(),
    content = content.map { it.toModel() },
    time = time,
    replyTo = target?.toModel(),
    replies = emptyList(),
    replyCount = 0,
    clientKey = clientKey,
)

internal fun Comment.toModel(): QzoneComment {
    val mappedReplies = replies.map { it.toModel() }
    return QzoneComment(
        id = id,
        author = user.toModel(),
        content = content.map { it.toModel() },
        time = time,
        replyTo = null,
        replies = mappedReplies,
        replyCount = replyCount.toInt().coerceAtLeast(mappedReplies.size),
        clientKey = clientKey,
    )
}

internal fun Feed.toModel(): QzoneFeed {
    val unionId = base.decodeUnionId()
    val resolvedFeedId = unionId.feedId.ifEmpty { base.feedId }
    val ref = QzoneFeed.Ref(
        feedId = resolvedFeedId,
        ugcId = unionId.ugcId,
        ufKey = unionId.ufKey,
        rawUnionId = base.rawUnionId.takeIf { it.isNotEmpty() }?.toHexString(),
        cellFeedTransfer = cellFeedTransfer?.takeIf { it.isNotEmpty() }?.toHexString(),
    )
    return QzoneFeed(
        feedId = resolvedFeedId,
        ugcId = unionId.ugcId,
        ufKey = unionId.ufKey,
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
                        QzoneFeed.Media.Image(
                            url = it.url,
                            width = it.width,
                            height = it.height,
                        )
                    }
                val videoUrl = it.video?.url.orEmpty().ifEmpty {
                    it.video?.urls?.firstOrNull()?.url?.url.orEmpty()
                }
                QzoneFeed.Media(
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
        comments = comments?.comments.orEmpty().map { it.toModel() },
        ref = ref,
    )
}
