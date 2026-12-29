package org.ntqqrev.acidify.internal.proto.qzone

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class StreamReq(
    @ProtoNumber(1) val ext: StCommonExt? = null,
    @ProtoNumber(2) val attachInfo: String? = null,
    @ProtoNumber(7) val refreshId: String,
    @ProtoNumber(11) val feedsMod: Int,
    @ProtoNumber(12) val splitMod: Int,
    @ProtoNumber(13) val enableRecommendTab: Boolean = false,
    @ProtoNumber(15) val directType: Int,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: qzone.QZoneBaseCommon$StCommonExt
    @Serializable
    class StCommonExt(
        @ProtoNumber(1) val mapInfo: Map<String, String>,
        @ProtoNumber(2) val attachInfo: String? = null,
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
    @ProtoNumber(1) val ext: StreamReq.StCommonExt? = null,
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
    @ProtoNumber(1) val ext: StreamReq.StCommonExt? = null,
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
    @ProtoNumber(1) val ext: StreamReq.StCommonExt? = null,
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZIntimateSpaceReader$StClientFeed
@Serializable
internal class FeedItem(
    @ProtoNumber(1) val feed: Feed? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StFeed
@Serializable
internal class Feed(
    @ProtoNumber(1) val base: FeedBase = FeedBase(),
    @ProtoNumber(2) val user: UserBlock? = null,
    @ProtoNumber(3) val title: ContentBlock? = null,
    @ProtoNumber(4) val summary: ContentBlock? = null,
    @ProtoNumber(5) val media: MediaBlock? = null,
    @ProtoNumber(6) val lbs: LbsBlock? = null,
    @ProtoNumber(7) val comments: CommentBlock? = null,
    @ProtoNumber(8) val likes: LikeBlock? = null,
    @ProtoNumber(10) val spaceInfo: SpaceInfoBlock? = null,
    @ProtoNumber(11) val visitor: VisitorBlock? = null,
    @ProtoNumber(15) val origin: Origin? = null,
    @ProtoNumber(32) val cellFeedTransfer: ByteArray? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StCellOrigin
@Serializable
internal class Origin(
    @ProtoNumber(1) val base: FeedBase = FeedBase(),
    @ProtoNumber(2) val user: UserBlock? = null,
    @ProtoNumber(3) val title: ContentBlock? = null,
    @ProtoNumber(4) val summary: ContentBlock? = null,
    @ProtoNumber(5) val media: MediaBlock? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StFeedCellCommon
@Serializable
internal class FeedBase(
    @ProtoNumber(1) val appId: Int = 0,
    @ProtoNumber(2) val subId: Int = 0,
    @ProtoNumber(3) val time: Long = 0,
    @ProtoNumber(4) val feedId: String = "",
    @ProtoNumber(5) val curLikeKey: String = "",
    @ProtoNumber(7) val clientKey: String = "",
    @ProtoNumber(9) val ugcKey: String = "",
    // Kept as raw ByteArray because this opaque server UnionID token is echoed back verbatim in FeedDetailReq/CommentReq/RepliesReq;
    // decoding into FeedUnionId and re-encoding would strip unknown fields. Decode on demand via FeedBase.decodeUnionId().
    @ProtoNumber(15) val rawUnionId: ByteArray = byteArrayOf(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$UnionID
@Serializable
internal class FeedUnionId(
    @ProtoNumber(1) val ufKey: String = "",
    @ProtoNumber(2) val ugcId: String = "",
    @ProtoNumber(3) val feedId: String = "",
    @ProtoNumber(4) val extIds: List<UnionExtId> = emptyList(),
    @ProtoNumber(6) val advId: ByteArray? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$UnionExtID
@Serializable
internal class UnionExtId(
    @ProtoNumber(1) val extIdType: Int = 0,
    @ProtoNumber(2) val numeric: Long = 0L,
    @ProtoNumber(3) val str: String = "",
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StFeedCellLBS
@Serializable
internal class LbsBlock(
    @ProtoNumber(1) val lbs: Lbs? = null,
    @ProtoNumber(2) val iconToken: String = "",
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StLBS
@Serializable
internal class Lbs(
    @ProtoNumber(1) val gps: Gps? = null,
    @ProtoNumber(2) val location: String = "",
    @ProtoNumber(3) val id: String = "",
    @ProtoNumber(4) val address: String = "",
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StGPS
@Serializable
internal class Gps(
    @ProtoNumber(1) val lat: Long = 0L,
    @ProtoNumber(2) val lon: Long = 0L,
    @ProtoNumber(3) val eType: Long = 0L,
    @ProtoNumber(4) val alt: Long = 0L,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StFeedCellSpaceInfo
@Serializable
internal class SpaceInfoBlock(
    @ProtoNumber(1) val spaceId: String = "",
    @ProtoNumber(2) val spaceType: Int = 0,
    @ProtoNumber(3) val spaceMembers: List<User> = emptyList(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StFeedCellVisitor
@Serializable
internal class VisitorBlock(
    @ProtoNumber(1) val viewNum: Int = 0,
    @ProtoNumber(2) val visitorNum: Int = 0,
    @ProtoNumber(3) val visitors: List<User> = emptyList(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StFeedCellUserInfo
@Serializable
internal class UserBlock(
    @ProtoNumber(1) val user: User? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StUser
@Serializable
internal class User(
    @ProtoNumber(1) val uid: String = "",
    @ProtoNumber(2) val nick: String = "",
    @ProtoNumber(10) val portrait: String = "",
    @ProtoNumber(13) val uin: String = "",
    @ProtoNumber(14) val dittoUin: Long = 0L,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StFeedCellSummary
@Serializable
internal class ContentBlock(
    @ProtoNumber(1) val parts: List<ContentPart> = emptyList(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StRichMsg
@Serializable
internal class ContentPart(
    @ProtoNumber(1) val type: Int = 0,
    @ProtoNumber(2) val content: String = "",
    @ProtoNumber(3) val uid: String = "",
    @ProtoNumber(4) val name: String = "",
    @ProtoNumber(6) val url: String = "",
    @ProtoNumber(7) val uin: String = "",
    @ProtoNumber(9) val dittoUin: Long = 0L,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StFeedCellMedia
@Serializable
internal class MediaBlock(
    @ProtoNumber(1) val items: List<MediaItem> = emptyList(),
    @ProtoNumber(2) val albumName: String = "",
    @ProtoNumber(3) val albumId: String = "",
    @ProtoNumber(4) val uploadNum: Int = 0,
    @ProtoNumber(5) val batchId: Long = 0L,
    @ProtoNumber(6) val albumCover: Image? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StMedia
@Serializable
internal class MediaItem(
    @ProtoNumber(1) val type: Int = 0,
    @ProtoNumber(2) val image: Image? = null,
    @ProtoNumber(3) val video: Video? = null,
    @ProtoNumber(4) val desc: String = "",
    @ProtoNumber(8) val uploadTime: Long = 0L,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StImage
@Serializable
internal class Image(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(4) val urls: List<SpecUrl> = emptyList(),
    @ProtoNumber(5) val defaultUrl: PicUrl? = null,
    // Stored as Long instead of Boolean because kotlinx.serialization.protobuf rejects varints other than 0/1, while QZone may send non-0/1 values.
    @ProtoNumber(6) val isGif: Long = 0,
    @ProtoNumber(8) val hasRaw: Long = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StPicSpecUrlEntry
@Serializable
internal class SpecUrl(
    @ProtoNumber(1) val spec: Int = 0,
    @ProtoNumber(2) val url: PicUrl? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StPicUrl
@Serializable
internal class PicUrl(
    @ProtoNumber(1) val url: String = "",
    @ProtoNumber(2) val width: Int = 0,
    @ProtoNumber(3) val height: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StVideo
@Serializable
internal class Video(
    @ProtoNumber(1) val id: String = "",
    @ProtoNumber(2) val url: String = "",
    @ProtoNumber(3) val cover: Image? = null,
    @ProtoNumber(4) val width: Int = 0,
    @ProtoNumber(5) val height: Int = 0,
    @ProtoNumber(6) val duration: Long = 0,
    @ProtoNumber(7) val urls: List<SpecUrl> = emptyList(),
    @ProtoNumber(8) val size: Long = 0L,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StFeedCellLike
@Serializable
internal class LikeBlock(
    @ProtoNumber(1) val count: Int = 0,
    @ProtoNumber(2) val liked: Boolean = false,
    @ProtoNumber(3) val users: List<UserBlock> = emptyList(),
    @ProtoNumber(4) val text: String = "",
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StFeedCellComment
@Serializable
internal class CommentBlock(
    @ProtoNumber(1) val count: Int = 0,
    @ProtoNumber(2) val comments: List<Comment> = emptyList(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StComment
@Serializable
internal class Comment(
    @ProtoNumber(1) val id: String = "",
    @ProtoNumber(2) val user: User? = null,
    @ProtoNumber(3) val content: List<ContentPart> = emptyList(),
    @ProtoNumber(4) val time: Long = 0,
    @ProtoNumber(5) val replies: List<Reply> = emptyList(),
    @ProtoNumber(6) val replyCount: Long = 0,
    @ProtoNumber(7) val clientKey: String = "",
    @ProtoNumber(8) val mediaItems: List<MediaItem> = emptyList(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StReply
@Serializable
internal class Reply(
    @ProtoNumber(1) val id: String = "",
    @ProtoNumber(2) val user: User? = null,
    @ProtoNumber(3) val content: List<ContentPart> = emptyList(),
    @ProtoNumber(4) val time: Long = 0,
    @ProtoNumber(5) val clientKey: String = "",
    @ProtoNumber(6) val target: User? = null,
)
