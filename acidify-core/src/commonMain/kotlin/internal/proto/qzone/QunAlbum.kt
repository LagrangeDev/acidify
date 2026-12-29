package org.ntqqrev.acidify.internal.proto.qzone

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// --- Requests (no default values so kotlinx.serialization.protobuf encodes zero/empty fields explicitly) ---

@Serializable
internal class QunGetMainPageReq(
    @ProtoNumber(1) val qunId: String,
)

@Serializable
internal class QunGetAlbumListReq(
    @ProtoNumber(1) val qunId: String,
    @ProtoNumber(2) val attachInfo: String,
)

@Serializable
internal class QunGetAlbumInfoReq(
    @ProtoNumber(1) val qunId: String,
    @ProtoNumber(2) val albumId: String,
)

@Serializable
internal class QunGetMediaListReq(
    @ProtoNumber(1) val qunId: String,
    @ProtoNumber(2) val albumId: String,
    @ProtoNumber(3) val batchId: Long,
    @ProtoNumber(4) val lloc: String,
    @ProtoNumber(5) val attachInfo: String,
    @ProtoNumber(6) val downloadStatus: Int,
    @ProtoNumber(7) val needDownloadedMask: Boolean,
)

@Serializable
internal class QunGetAllAlbumListReq(
    @ProtoNumber(1) val attachInfo: String,
)

@Serializable
internal class QunGetRightReq(
    @ProtoNumber(1) val qunId: String,
)

// --- Responses ---

@Serializable
internal class QunGetMainPageRsp(
    @ProtoNumber(1) val albumCount: Int = 0,
    @ProtoNumber(2) val mediaCount: Int = 0,
)

@Serializable
internal class QunGetAlbumListRsp(
    @ProtoNumber(1) val albumList: List<QunAlbumInfo> = emptyList(),
    @ProtoNumber(2) val attachInfo: String = "",
    @ProtoNumber(3) val hasMore: Long = 0,
    @ProtoNumber(4) val right: QunRight? = null,
)

@Serializable
internal class QunGetAlbumInfoRsp(
    @ProtoNumber(1) val albumInfo: QunAlbumInfo? = null,
)

@Serializable
internal class QunGetMediaListRsp(
    @ProtoNumber(1) val album: QunAlbumInfo? = null,
    @ProtoNumber(2) val batchList: List<QunBatchInfo> = emptyList(),
    @ProtoNumber(3) val mediaList: List<QunMedia> = emptyList(),
    @ProtoNumber(4) val prevAttachInfo: String = "",
    @ProtoNumber(5) val nextAttachInfo: String = "",
    @ProtoNumber(6) val prevHasMore: Long = 0,
    @ProtoNumber(7) val nextHasMore: Long = 0,
    @ProtoNumber(8) val mediaIndex: Int = 0,
    @ProtoNumber(9) val right: QunRight? = null,
    @ProtoNumber(11) val filterMaskMaxPullCount: Int = 0,
    @ProtoNumber(12) val totalCount: Int = 0,
)

@Serializable
internal class QunGetAllAlbumListRsp(
    @ProtoNumber(1) val qunList: List<QunAlbumSummaryProto> = emptyList(),
    @ProtoNumber(2) val attachInfo: String = "",
    @ProtoNumber(3) val hasMore: Long = 0,
)

@Serializable
internal class QunGetRightRsp(
    @ProtoNumber(1) val right: QunRight? = null,
)

// --- Shared Sub-Messages ---

@Serializable
internal class QunRight(
    @ProtoNumber(1) val rights: List<Int> = emptyList(),
    @ProtoNumber(2) val normalUpload: Long = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseAlbumMeta$AlbumInfo
@Serializable
internal class QunAlbumInfo(
    @ProtoNumber(1) val albumId: String = "",
    @ProtoNumber(2) val owner: String = "",
    @ProtoNumber(3) val name: String = "",
    @ProtoNumber(4) val desc: String = "",
    @ProtoNumber(5) val createTime: Long = 0,
    @ProtoNumber(6) val modifyTime: Long = 0,
    @ProtoNumber(7) val lastUploadTime: Long = 0,
    @ProtoNumber(8) val uploadNumber: Long = 0,
    @ProtoNumber(9) val cover: QunMedia? = null,
    @ProtoNumber(10) val creator: QunUser? = null,
    @ProtoNumber(11) val topFlag: Long = 0,
    @ProtoNumber(12) val busiType: Int = 0,
    @ProtoNumber(13) val status: Int = 0,
    @ProtoNumber(15) val allowShare: Long = 0,
    @ProtoNumber(16) val isSubscribe: Long = 0,
    @ProtoNumber(17) val bitmap: String = "",
    @ProtoNumber(18) val isShareAlbum: Long = 0,
    @ProtoNumber(20) val qzAlbumType: Int = 0,
    @ProtoNumber(23) val coverType: Int = 0,
    @ProtoNumber(26) val defaultDesc: String = "",
    @ProtoNumber(30) val sortType: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseAlbumMeta$BatchInfo
@Serializable
internal class QunBatchInfo(
    @ProtoNumber(1) val batchId: Long = 0,
    @ProtoNumber(2) val desc: String = "",
    @ProtoNumber(3) val showTime: String = "",
    @ProtoNumber(4) val user: QunUser? = null,
    @ProtoNumber(5) val lbs: QunLbs? = null,
    @ProtoNumber(6) val medias: List<QunMedia> = emptyList(),
    @ProtoNumber(7) val originUploadNumber: Long = 0,
    @ProtoNumber(8) val uploadNumber: Long = 0,
    @ProtoNumber(10) val linkType: Int = 0,
    @ProtoNumber(11) val subTitle: String = "",
    @ProtoNumber(13) val dayTime: Long = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StMedia
@Serializable
internal class QunMedia(
    @ProtoNumber(1) val type: Int = 0,
    @ProtoNumber(2) val image: QunImage? = null,
    @ProtoNumber(3) val video: QunVideo? = null,
    @ProtoNumber(4) val desc: String = "",
    @ProtoNumber(5) val lbs: QunLbs? = null,
    @ProtoNumber(6) val uploader: String = "",
    @ProtoNumber(7) val batchId: Long = 0,
    @ProtoNumber(8) val uploadTime: Long = 0,
    @ProtoNumber(9) val uploadOrder: Int = 0,
    @ProtoNumber(10) val like: QunLike? = null,
    @ProtoNumber(11) val comment: QunMediaComment? = null,
    @ProtoNumber(12) val uploadUser: QunUser? = null,
    @ProtoNumber(14) val shootTime: Long = 0,
    @ProtoNumber(15) val linkId: Long = 0,
    @ProtoNumber(16) val opMask: List<Int> = emptyList(),
    @ProtoNumber(17) val lbsSource: Int = 0,
    @ProtoNumber(18) val isLivePhoto: Long = 0,
    @ProtoNumber(20) val clientKey: String = "",
    @ProtoNumber(21) val fileSize: Long = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StImage
@Serializable
internal class QunImage(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val sloc: String = "",
    @ProtoNumber(3) val lloc: String = "",
    @ProtoNumber(4) val photoUrl: List<QunSpecUrl> = emptyList(),
    @ProtoNumber(5) val defaultUrl: PicUrl? = null,
    // Stored as Long instead of Boolean because kotlinx.serialization.protobuf rejects varints other than 0/1, while QZone may send non-0/1 values.
    @ProtoNumber(6) val isGif: Long = 0,
    @ProtoNumber(7) val type: Int = 0,
    // Stored as Long instead of Boolean for the same kotlinx.serialization.protobuf strict-boolean reason.
    @ProtoNumber(8) val hasRaw: Long = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StVideo
@Serializable
internal class QunVideo(
    @ProtoNumber(1) val id: String = "",
    @ProtoNumber(2) val url: String = "",
    @ProtoNumber(3) val cover: QunImage? = null,
    @ProtoNumber(4) val width: Int = 0,
    @ProtoNumber(5) val height: Int = 0,
    @ProtoNumber(6) val videoTime: Long = 0,
    @ProtoNumber(7) val videoUrl: List<QunSpecUrl> = emptyList(),
    @ProtoNumber(8) val size: Long = 0L,
    // Stored as Long instead of Boolean because kotlinx.serialization.protobuf rejects varints other than 0/1.
    @ProtoNumber(9) val hasRaw: Long = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StPicSpecUrlEntry
@Serializable
internal class QunSpecUrl(
    @ProtoNumber(1) val spec: Int = 0,
    @ProtoNumber(2) val url: PicUrl? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StUser
@Serializable
internal class QunUser(
    @ProtoNumber(1) val uid: String = "",
    @ProtoNumber(2) val nick: String = "",
    @ProtoNumber(10) val portrait: String = "",
    @ProtoNumber(13) val uin: String = "",
    @ProtoNumber(14) val dittoUin: Long = 0L,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StMediaLike
@Serializable
internal class QunLike(
    @ProtoNumber(1) val key: String = "",
    @ProtoNumber(2) val count: Int = 0,
    // Stored as Long instead of Boolean because kotlinx.serialization.protobuf rejects varints other than 0/1, while QZone may send non-0/1 values.
    @ProtoNumber(3) val liked: Long = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StMediaComment
@Serializable
internal class QunMediaComment(
    @ProtoNumber(1) val count: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StLBS
@Serializable
internal class QunLbs(
    @ProtoNumber(1) val gps: QunGps? = null,
    @ProtoNumber(2) val location: String = "",
    @ProtoNumber(3) val lbsId: String = "",
    @ProtoNumber(4) val address: String = "",
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qzone.QZoneBaseMeta$StGPS
@Serializable
internal class QunGps(
    @ProtoNumber(1) val lat: Long = 0,
    @ProtoNumber(2) val lon: Long = 0,
    @ProtoNumber(3) val eType: Long = 0,
    @ProtoNumber(4) val alt: Long = 0,
)

@Serializable
internal class QunAlbumSummaryProto(
    @ProtoNumber(1) val qunId: String = "",
    @ProtoNumber(2) val qunName: String = "",
    @ProtoNumber(3) val qunIconUrl: String = "",
    @ProtoNumber(4) val albumNum: Int = 0,
    @ProtoNumber(5) val mediaNum: Int = 0,
    @ProtoNumber(6) val latestPromptText: String = "",
    @ProtoNumber(7) val latestPromptUin: String = "",
    @ProtoNumber(8) val mediaList: List<QunMedia> = emptyList(),
    @ProtoNumber(9) val unreadNum: Int = 0,
    @ProtoNumber(10) val isTopped: Long = 0,
)
