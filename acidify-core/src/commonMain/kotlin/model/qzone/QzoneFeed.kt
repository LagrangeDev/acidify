package org.ntqqrev.acidify.model.qzone

import kotlinx.serialization.Serializable

@Serializable
public data class QzoneFeedCursor(
    public val attachInfo: String,
    public val refreshId: String? = null,
)

@Serializable
public data class QzoneFeedPage(
    public val feeds: List<QzoneFeed>,
    public val nextCursor: QzoneFeedCursor?,
)

@Serializable
public data class QzoneFeedRef(
    public val feedId: String = "",
    public val ugcId: String = "",
    public val ufKey: String = "",
    public val rawUnionId: String? = null,
    public val cellFeedTransfer: String? = null,
)

@Serializable
public data class QzoneFeedDetail(
    public val feed: QzoneFeed?,
    public val nextAttachInfo: String?,
)

@Serializable
public data class QzoneCommentRef(
    public val id: String,
    public val author: QzoneUser? = null,
    public val time: Long = 0,
    public val clientKey: String = "",
)

@Serializable
public data class QzoneCommentPage(
    public val totalCount: Int,
    public val comments: List<QzoneComment>,
    public val nextAttachInfo: String?,
)

@Serializable
public data class QzoneReplyPage(
    public val totalCount: Int,
    public val replies: List<QzoneComment>,
    public val nextAttachInfo: String?,
)

@Serializable
public data class QzoneFeed(
    public val feedId: String,
    public val ugcId: String,
    public val ufKey: String,
    public val appId: Int,
    public val time: Long,
    public val author: QzoneUser,
    public val title: List<QzoneContentPart>,
    public val summary: List<QzoneContentPart>,
    public val media: List<QzoneMedia>,
    public val origin: QzoneFeed?,
    public val likeCount: Int,
    public val liked: Boolean,
    public val likes: List<QzoneUser>,
    public val commentCount: Int,
    public val comments: List<QzoneComment>,
    public val ref: QzoneFeedRef = QzoneFeedRef(
        feedId = feedId,
        ugcId = ugcId,
        ufKey = ufKey,
    ),
)

@Serializable
public data class QzoneUser(
    public val uin: Long,
    public val uid: String,
    public val nickname: String,
)

@Serializable
public data class QzoneContentPart(
    public val type: Int,
    public val content: String,
    public val name: String,
    public val url: String,
    public val uin: Long,
)

@Serializable
public data class QzoneMedia(
    public val images: List<QzoneImage>,
    public val isVideo: Boolean,
    public val videoUrl: String,
    public val duration: Long,
)

@Serializable
public data class QzoneImage(
    public val url: String,
    public val width: Int,
    public val height: Int,
)

@Serializable
public data class QzoneComment(
    public val id: String,
    public val author: QzoneUser,
    public val content: List<QzoneContentPart>,
    public val time: Long,
    public val replyTo: QzoneUser?,
    public val replies: List<QzoneComment>,
    public val replyCount: Int = replies.size,
    public val clientKey: String = "",
) {
    public fun toRef(): QzoneCommentRef = QzoneCommentRef(
        id = id,
        author = author,
        time = time,
        clientKey = clientKey,
    )
}
