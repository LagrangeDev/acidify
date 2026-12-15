package org.ntqqrev.acidify.internal.proto.qzone

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class StreamReq(
    @ProtoNumber(1) val ext: Ext? = null,
    @ProtoNumber(2) val attachInfo: String? = null,
    @ProtoNumber(7) val refreshId: String,
    @ProtoNumber(11) val feedsMod: Int,
    @ProtoNumber(12) val splitMod: Int,
    @ProtoNumber(13) val enableRecommendTab: Boolean = false,
    @ProtoNumber(15) val directType: Int,
) {
    @Serializable
    class Ext(
        @ProtoNumber(1) val mapInfo: Map<String, String>,
    )
}

@Serializable
internal class MainPageReq(
    @ProtoNumber(3) val hostUin: String,
    @ProtoNumber(4) val attachInfo: String? = null,
)

// StreamRsp and MainPageRsp share these fields.
@Serializable
internal class FeedsRsp(
    @ProtoNumber(2) val feeds: List<FeedItem> = emptyList(),
    @ProtoNumber(3) val attachInfo: String = "",
    @ProtoNumber(4) val hasMore: Boolean = false,
)

@Serializable
internal class FeedDetailReq(
    @ProtoNumber(1) val ext: StreamReq.Ext? = null,
    @ProtoNumber(2) val feedUnionId: ByteArray? = null,
    @ProtoNumber(3) val clientKey: String? = null,
    @ProtoNumber(4) val shareKey: String? = null,
    @ProtoNumber(5) val attachInfo: String? = null,
    @ProtoNumber(6) val entryUrlSchema: String? = null,
    @ProtoNumber(9) val cellFeedTransfer: ByteArray? = null,
)

@Serializable
internal class FeedDetailRsp(
    @ProtoNumber(2) val feed: FeedItem? = null,
    @ProtoNumber(3) val attachInfo: String = "",
    @ProtoNumber(4) val hasMore: Boolean = false,
)

@Serializable
internal class CommentReq(
    @ProtoNumber(1) val ext: StreamReq.Ext? = null,
    @ProtoNumber(2) val feedUnionId: ByteArray? = null,
    @ProtoNumber(3) val attachInfo: String? = null,
    @ProtoNumber(4) val cellFeedTransfer: ByteArray? = null,
)

@Serializable
internal class CommentRsp(
    @ProtoNumber(2) val comments: CommentBlock? = null,
    @ProtoNumber(3) val hasMore: Boolean = false,
    @ProtoNumber(4) val attachInfo: String = "",
)

@Serializable
internal class RepliesReq(
    @ProtoNumber(1) val ext: StreamReq.Ext? = null,
    @ProtoNumber(2) val feedUnionId: ByteArray? = null,
    @ProtoNumber(3) val commentAttachInfo: String? = null,
    @ProtoNumber(4) val comment: Comment? = null,
    @ProtoNumber(6) val replyAttachInfo: String? = null,
    @ProtoNumber(7) val cellFeedTransfer: ByteArray? = null,
)

@Serializable
internal class RepliesRsp(
    @ProtoNumber(2) val totalCount: Int = 0,
    @ProtoNumber(3) val replies: List<Reply> = emptyList(),
    @ProtoNumber(4) val hasMore: Boolean = false,
    @ProtoNumber(5) val replyAttachInfo: String = "",
)

@Serializable
internal class FeedItem(
    @ProtoNumber(1) val feed: Feed? = null,
)

@Serializable
internal class Feed(
    @ProtoNumber(1) val base: FeedBase = FeedBase(),
    @ProtoNumber(2) val user: UserBlock? = null,
    @ProtoNumber(3) val title: ContentBlock? = null,
    @ProtoNumber(4) val summary: ContentBlock? = null,
    @ProtoNumber(5) val media: MediaBlock? = null,
    @ProtoNumber(7) val comments: CommentBlock? = null,
    @ProtoNumber(8) val likes: LikeBlock? = null,
    @ProtoNumber(15) val origin: Origin? = null,
    @ProtoNumber(32) val cellFeedTransfer: ByteArray? = null,
)

@Serializable
internal class Origin(
    @ProtoNumber(1) val base: FeedBase = FeedBase(),
    @ProtoNumber(2) val user: UserBlock? = null,
    @ProtoNumber(3) val title: ContentBlock? = null,
    @ProtoNumber(4) val summary: ContentBlock? = null,
    @ProtoNumber(5) val media: MediaBlock? = null,
)

@Serializable
internal class FeedBase(
    @ProtoNumber(1) val appId: Int = 0,
    @ProtoNumber(3) val time: Long = 0,
    @ProtoNumber(4) val feedId: String = "",
    @ProtoNumber(15) val rawUnionId: ByteArray = byteArrayOf(),
)

@Serializable
internal class FeedUnionId(
    @ProtoNumber(1) val ufKey: String = "",
    @ProtoNumber(2) val ugcId: String = "",
    @ProtoNumber(3) val feedId: String = "",
    @ProtoNumber(6) val advId: ByteArray? = null,
)

@Serializable
internal class UserBlock(
    @ProtoNumber(1) val user: User? = null,
)

@Serializable
internal class User(
    @ProtoNumber(1) val uid: String = "",
    @ProtoNumber(2) val nick: String = "",
    @ProtoNumber(13) val uin: String = "",
)

@Serializable
internal class ContentBlock(
    @ProtoNumber(1) val parts: List<ContentPart> = emptyList(),
)

@Serializable
internal class ContentPart(
    @ProtoNumber(1) val type: Int = 0,
    @ProtoNumber(2) val content: String = "",
    @ProtoNumber(4) val name: String = "",
    @ProtoNumber(6) val url: String = "",
    @ProtoNumber(7) val uin: String = "",
)

@Serializable
internal class MediaBlock(
    @ProtoNumber(1) val items: List<MediaItem> = emptyList(),
    @ProtoNumber(6) val albumCover: Image? = null,
)

@Serializable
internal class MediaItem(
    @ProtoNumber(2) val image: Image? = null,
    @ProtoNumber(3) val video: Video? = null,
)

@Serializable
internal class Image(
    @ProtoNumber(4) val urls: List<SpecUrl> = emptyList(),
    @ProtoNumber(5) val defaultUrl: PicUrl? = null,
)

@Serializable
internal class SpecUrl(
    @ProtoNumber(2) val url: PicUrl? = null,
)

@Serializable
internal class PicUrl(
    @ProtoNumber(1) val url: String = "",
    @ProtoNumber(2) val width: Int = 0,
    @ProtoNumber(3) val height: Int = 0,
)

@Serializable
internal class Video(
    @ProtoNumber(2) val url: String = "",
    @ProtoNumber(3) val cover: Image? = null,
    @ProtoNumber(6) val duration: Long = 0,
    @ProtoNumber(7) val urls: List<SpecUrl> = emptyList(),
)

@Serializable
internal class LikeBlock(
    @ProtoNumber(1) val count: Int = 0,
    @ProtoNumber(2) val liked: Boolean = false,
    @ProtoNumber(3) val users: List<UserBlock> = emptyList(),
)

@Serializable
internal class CommentBlock(
    @ProtoNumber(1) val count: Int = 0,
    @ProtoNumber(2) val comments: List<Comment> = emptyList(),
)

@Serializable
internal class Comment(
    @ProtoNumber(1) val id: String = "",
    @ProtoNumber(2) val user: User? = null,
    @ProtoNumber(3) val content: List<ContentPart> = emptyList(),
    @ProtoNumber(4) val time: Long = 0,
    @ProtoNumber(5) val replies: List<Reply> = emptyList(),
    @ProtoNumber(6) val replyCount: Long = 0,
    @ProtoNumber(7) val clientKey: String = "",
)

@Serializable
internal class Reply(
    @ProtoNumber(1) val id: String = "",
    @ProtoNumber(2) val user: User? = null,
    @ProtoNumber(3) val content: List<ContentPart> = emptyList(),
    @ProtoNumber(4) val time: Long = 0,
    @ProtoNumber(5) val clientKey: String = "",
    @ProtoNumber(6) val target: User? = null,
)
