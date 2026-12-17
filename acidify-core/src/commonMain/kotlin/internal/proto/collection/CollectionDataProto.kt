package org.ntqqrev.acidify.internal.proto.collection

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

/**
 * Weiyun Collector item metadata (`DecodeCollectionInfo` in `collection_svr_codec.cc`).
 */
@Serializable
internal class CollectionInfoPb(
    @ProtoNumber(1) val cid: String = "",
    @ProtoNumber(2) val type: Int = 0,
    @ProtoNumber(3) val status: Int = 0,
    @ProtoNumber(4) val author: CollectionAuthorPb = CollectionAuthorPb(),
    @ProtoNumber(5) val bid: Int = 0,
    @ProtoNumber(6) val subBid: Int = 0,
    @ProtoNumber(7) val ext: String = "",
    @ProtoNumber(8) val category: Int = 0,
    @ProtoNumber(9) val createTime: Long = 0L,
    @ProtoNumber(10) val collectTime: Long = 0L,
    @ProtoNumber(11) val modifyTime: Long = 0L,
    @ProtoNumber(12) val sequence: Long = 0L,
    @ProtoNumber(13) val bizKey: String = "",
    @ProtoNumber(14) val bizDataList: List<String> = emptyList(),
    @ProtoNumber(15) val summary: CollectionSummaryPb? = null,
    @ProtoNumber(16) val isFavorite: Boolean = false,
    @ProtoNumber(17) val extTime: Long = 0L,
    @ProtoNumber(18) val shareUrl: String = "",
    @ProtoNumber(19) val shareStatus: Int = 0,
    @ProtoNumber(20) val customGroupId: Int = 0,
    @ProtoNumber(21) val securityBeat: Int = 0,
    @ProtoNumber(506) val qzoneUgcKey: String = "",
)

@Serializable
internal class CollectionAuthorPb(
    @ProtoNumber(1) val type: Int = 0,
    @ProtoNumber(2) val numId: Long = 0L,
    @ProtoNumber(3) val strId: String = "",
    @ProtoNumber(4) val groupId: Long = 0L,
    @ProtoNumber(5) val groupName: String = "",
    @ProtoNumber(6) val uid: String = "",
)

/**
 * Image attachment metadata (`DecodeCollectionPicInfo`).
 * Note: `md5` (f2) and `sha1` (f3) are raw bytes on the wire and hex-encoded to lowercase strings on decode.
 */
@Serializable
internal class CollectionPicInfoPb(
    @ProtoNumber(1) val uri: String = "",
    @ProtoNumber(2) val md5: ByteArray = byteArrayOf(),
    @ProtoNumber(3) val sha1: ByteArray = byteArrayOf(),
    @ProtoNumber(4) val name: String = "",
    @ProtoNumber(5) val note: String = "",
    @ProtoNumber(6) val width: Int = 0,
    @ProtoNumber(7) val height: Int = 0,
    @ProtoNumber(8) val size: Int = 0,
    @ProtoNumber(9) val type: Int = 0,
    @ProtoNumber(10) val owner: CollectionAuthorPb? = null,
    @ProtoNumber(11) val picId: String = "",
)

/**
 * File attachment metadata (`DecodeCollectionFileInfo`).
 * Note: `md5` (f7) and `sha1` (f8) are raw bytes on the wire and hex-encoded to lowercase strings on decode.
 */
@Serializable
internal class CollectionFileInfoPb(
    @ProtoNumber(1) val src: Int = 0,
    @ProtoNumber(2) val uid: Long = 0L,
    @ProtoNumber(3) val bid: Int = 0,
    @ProtoNumber(4) val fid: String = "",
    @ProtoNumber(5) val name: String = "",
    @ProtoNumber(6) val size: Long = 0L,
    @ProtoNumber(7) val md5: ByteArray = byteArrayOf(),
    @ProtoNumber(8) val sha1: ByteArray = byteArrayOf(),
    @ProtoNumber(9) val category: Int = 0,
    @ProtoNumber(10) val ntUid: String = "",
)

/**
 * Outgoing file info for `ApplyDownloadFileReq` (`EncodeCollectionFileInfo`).
 * Fields intentionally omit `= 0` defaults so zero values are encoded under `encodeDefaults = false`.
 */
@Serializable
internal class CollectionFileInfoReqPb(
    @ProtoNumber(1) val src: Int,
    @ProtoNumber(2) val uid: Long,
    @ProtoNumber(3) val bid: Int,
    @ProtoNumber(4) val fid: String,
    @ProtoNumber(5) val name: String,
    @ProtoNumber(6) val size: Long,
    @ProtoNumber(7) val md5: ByteArray,
    @ProtoNumber(8) val sha1: ByteArray,
    @ProtoNumber(9) val category: Int,
    @ProtoNumber(10) val ntUid: String,
)

@Serializable
internal class CollectionSummaryPb(
    @ProtoNumber(1) val textSummary: CollectionTextSummaryPb? = null,
    @ProtoNumber(2) val linkSummary: CollectionLinkSummaryPb? = null,
    @ProtoNumber(3) val gallerySummary: CollectionGallerySummaryPb? = null,
    @ProtoNumber(4) val audioSummary: CollectionAudioSummaryPb? = null,
    @ProtoNumber(5) val videoSummary: CollectionVideoSummaryPb? = null,
    @ProtoNumber(6) val fileSummary: CollectionFileSummaryPb? = null,
    @ProtoNumber(7) val locationSummary: CollectionLocationSummaryPb? = null,
    @ProtoNumber(8) val richMediaSummary: CollectionRichMediaSummaryPb? = null,
)

@Serializable
internal class CollectionTextSummaryPb(
    @ProtoNumber(1) val brief: String = "",
    @ProtoNumber(2) val hasEmoji: Boolean = false,
)

@Serializable
internal class CollectionLinkSummaryPb(
    @ProtoNumber(1) val url: String = "",
    @ProtoNumber(2) val title: String = "",
    @ProtoNumber(3) val publisher: String = "",
    @ProtoNumber(4) val brief: String = "",
    @ProtoNumber(5) val picList: List<CollectionPicInfoPb> = emptyList(),
    @ProtoNumber(6) val type: Int = 0,
    @ProtoNumber(7) val resourceUrl: String = "",
)

@Serializable
internal class CollectionGallerySummaryPb(
    @ProtoNumber(1) val picList: List<CollectionPicInfoPb> = emptyList(),
    @ProtoNumber(2) val notes: String = "",
)

@Serializable
internal class CollectionAudioSummaryPb(
    @ProtoNumber(1) val duration: Int = 0,
    @ProtoNumber(2) val stt: String = "",
    @ProtoNumber(3) val note: String = "",
)

@Serializable
internal class CollectionVideoSummaryPb(
    @ProtoNumber(1) val title: String = "",
    @ProtoNumber(2) val duration: Int = 0,
    @ProtoNumber(3) val format: Int = 0,
    @ProtoNumber(10) val category: Int = 0,
    @ProtoNumber(20) val previewType: Int = 0,
    @ProtoNumber(21) val previewPicInfo: CollectionPicInfoPb? = null,
    @ProtoNumber(30) val storeType: Int = 0,
    @ProtoNumber(31) val storeFileInfo: CollectionFileInfoPb? = null,
)

@Serializable
internal class CollectionFileSummaryPb(
    @ProtoNumber(1) val fileInfo: CollectionFileInfoPb? = null,
    @ProtoNumber(2) val srcFileInfo: CollectionFileInfoPb? = null,
)

@Serializable
internal class CollectionLocationSummaryPb(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val latitude: Double = 0.0,
    @ProtoNumber(3) val longitude: Double = 0.0,
    @ProtoNumber(4) val altitude: Double = 0.0,
    @ProtoNumber(5) val address: String = "",
    @ProtoNumber(6) val note: String = "",
)

@Serializable
internal class CollectionRichMediaSummaryPb(
    @ProtoNumber(1) val title: String = "",
    @ProtoNumber(2) val subTitle: String = "",
    @ProtoNumber(3) val brief: String = "",
    @ProtoNumber(4) val picList: List<CollectionPicInfoPb> = emptyList(),
    @ProtoNumber(5) val contentType: Int = 0,
    @ProtoNumber(6) val originalUri: String = "",
    @ProtoNumber(7) val publisher: String = "",
    @ProtoNumber(8) val richMediaVersion: Int = 0,
)

@Serializable
internal class CollectionContentPb(
    @ProtoNumber(1) val textContent: CollectionTextContentPb? = null,
    @ProtoNumber(4) val audioContent: CollectionAudioContentPb? = null,
    @ProtoNumber(8) val richMediaContent: CollectionRichMediaContentPb? = null,
)

@Serializable
internal class CollectionTextContentPb(
    @ProtoNumber(1) val data: String = "",
    @ProtoNumber(2) val hasEmoji: Boolean = false,
)

@Serializable
internal class CollectionAudioContentPb(
    @ProtoNumber(1) val data: ByteArray = byteArrayOf(),
)

@Serializable
internal class CollectionRichMediaContentPb(
    @ProtoNumber(1) val richMedia: CollectionRichMediaPb? = null,
    @ProtoNumber(2) val rawData: String = "",
    @ProtoNumber(3) val bizDataList: List<String> = emptyList(),
    @ProtoNumber(4) val picList: List<CollectionPicInfoPb> = emptyList(),
    @ProtoNumber(5) val fileList: List<CollectionFileInfoPb> = emptyList(),
)

@Serializable
internal class CollectionRichMediaPb(
    @ProtoNumber(1) val sections: List<CollectionRichMediaSectionPb> = emptyList(),
)

@Serializable
internal class CollectionRichMediaSectionPb(
    @ProtoNumber(1) val items: List<CollectionRichMediaItemPb> = emptyList(),
)

@Serializable
internal class CollectionRichMediaItemPb(
    @ProtoNumber(1) val type: Int = 0,
    @ProtoNumber(2) val paragraph: CollectionParagraphPb? = null,
    @ProtoNumber(3) val anchor: CollectionAnchorPb? = null,
    @ProtoNumber(4) val picInfo: CollectionPicInfoPb? = null,
)

@Serializable
internal class CollectionParagraphPb(
    @ProtoNumber(1) val text: String = "",
    @ProtoNumber(2) val style: CollectionStylePb? = null,
)

@Serializable
internal class CollectionAnchorPb(
    @ProtoNumber(1) val text: String = "",
    @ProtoNumber(2) val url: String = "",
)

@Serializable
internal class CollectionStylePb(
    @ProtoNumber(1) val style1: String = "",
    @ProtoNumber(2) val style2: String = "",
    @ProtoNumber(3) val style3: String = "",
    @ProtoNumber(4) val style4: String = "",
)

// ======== Outgoing Write Request PB Models (no zero-value defaults for proto2 safety) ========

@Serializable
internal class CollectionAuthorReqPb(
    @ProtoNumber(1) val type: Int,
    @ProtoNumber(2) val numId: Long,
    @ProtoNumber(3) val strId: String,
    @ProtoNumber(4) val groupId: Long,
    @ProtoNumber(5) val groupName: String,
    @ProtoNumber(6) val uid: String,
)

@Serializable
internal class CollectionPicInfoReqPb(
    @ProtoNumber(1) val uri: String,
    @ProtoNumber(2) val md5: ByteArray,
    @ProtoNumber(3) val sha1: ByteArray,
    @ProtoNumber(4) val name: String,
    @ProtoNumber(5) val note: String,
    @ProtoNumber(6) val width: Int,
    @ProtoNumber(7) val height: Int,
    @ProtoNumber(8) val size: Int,
    @ProtoNumber(9) val type: Int,
    @ProtoNumber(10) val owner: CollectionAuthorReqPb? = null,
    @ProtoNumber(11) val picId: String,
)

@Serializable
internal class CollectionCommonInfoReqPb(
    @ProtoNumber(1) val bid: Int,
    @ProtoNumber(2) val category: Int,
    @ProtoNumber(3) val author: CollectionAuthorReqPb,
    @ProtoNumber(4) val createTime: Long,
    @ProtoNumber(5) val collectTime: Long,
    @ProtoNumber(6) val bizKey: String,
    @ProtoNumber(7) val bizDataList: List<String> = emptyList(),
    @ProtoNumber(9) val customGroupId: Int,
    @ProtoNumber(10) val flag: Int,
    @ProtoNumber(507) val qzoneUgcKey: String,
)

@Serializable
internal class CollectionTextSummaryReqPb(
    @ProtoNumber(1) val brief: String,
    @ProtoNumber(2) val hasEmoji: Boolean,
)

@Serializable
internal class CollectionLinkSummaryReqPb(
    @ProtoNumber(1) val url: String,
    @ProtoNumber(2) val title: String,
    @ProtoNumber(3) val publisher: String,
    @ProtoNumber(4) val brief: String,
    @ProtoNumber(5) val picList: List<CollectionPicInfoReqPb> = emptyList(),
    @ProtoNumber(6) val type: Int,
    @ProtoNumber(7) val resourceUrl: String,
)

@Serializable
internal class CollectionGallerySummaryReqPb(
    @ProtoNumber(1) val picList: List<CollectionPicInfoReqPb> = emptyList(),
    @ProtoNumber(2) val notes: String,
)

@Serializable
internal class CollectionAudioSummaryReqPb(
    @ProtoNumber(1) val duration: Int,
    @ProtoNumber(2) val stt: String,
    @ProtoNumber(3) val note: String,
)

@Serializable
internal class CollectionVideoSummaryReqPb(
    @ProtoNumber(1) val title: String,
    @ProtoNumber(2) val duration: Int,
    @ProtoNumber(3) val format: Int,
    @ProtoNumber(10) val category: Int,
    @ProtoNumber(20) val previewType: Int,
    @ProtoNumber(21) val previewPicInfo: CollectionPicInfoReqPb? = null,
    @ProtoNumber(30) val storeType: Int,
    @ProtoNumber(31) val storeFileInfo: CollectionFileInfoReqPb? = null,
)

@Serializable
internal class CollectionFileSummaryReqPb(
    @ProtoNumber(1) val fileInfo: CollectionFileInfoReqPb? = null,
    @ProtoNumber(2) val srcFileInfo: CollectionFileInfoReqPb? = null,
)

@Serializable
internal class CollectionLocationSummaryReqPb(
    @ProtoNumber(1) val name: String,
    @ProtoNumber(2) val latitude: Double,
    @ProtoNumber(3) val longitude: Double,
    @ProtoNumber(4) val altitude: Double,
    @ProtoNumber(5) val address: String,
    @ProtoNumber(6) val note: String,
)

@Serializable
internal class CollectionRichMediaSummaryReqPb(
    @ProtoNumber(1) val title: String,
    @ProtoNumber(2) val subTitle: String,
    @ProtoNumber(3) val brief: String,
    @ProtoNumber(4) val picList: List<CollectionPicInfoReqPb> = emptyList(),
    @ProtoNumber(5) val contentType: Int,
    @ProtoNumber(6) val originalUri: String,
    @ProtoNumber(7) val publisher: String,
    @ProtoNumber(8) val richMediaVersion: Int,
)

@Serializable
internal class CollectionSummaryReqPb(
    @ProtoNumber(1) val textSummary: CollectionTextSummaryReqPb? = null,
    @ProtoNumber(2) val linkSummary: CollectionLinkSummaryReqPb? = null,
    @ProtoNumber(3) val gallerySummary: CollectionGallerySummaryReqPb? = null,
    @ProtoNumber(4) val audioSummary: CollectionAudioSummaryReqPb? = null,
    @ProtoNumber(5) val videoSummary: CollectionVideoSummaryReqPb? = null,
    @ProtoNumber(6) val fileSummary: CollectionFileSummaryReqPb? = null,
    @ProtoNumber(7) val locationSummary: CollectionLocationSummaryReqPb? = null,
    @ProtoNumber(8) val richMediaSummary: CollectionRichMediaSummaryReqPb? = null,
)

@Serializable
internal class CollectionInfoReqPb(
    @ProtoNumber(1) val cid: String,
    @ProtoNumber(2) val type: Int,
    @ProtoNumber(3) val status: Int,
    @ProtoNumber(4) val author: CollectionAuthorReqPb,
    @ProtoNumber(5) val bid: Int,
    @ProtoNumber(6) val subBid: Int,
    @ProtoNumber(7) val ext: String,
    @ProtoNumber(8) val category: Int,
    @ProtoNumber(9) val createTime: Long,
    @ProtoNumber(10) val collectTime: Long,
    @ProtoNumber(11) val modifyTime: Long,
    @ProtoNumber(12) val sequence: Long,
    @ProtoNumber(13) val bizKey: String,
    @ProtoNumber(14) val bizDataList: List<String> = emptyList(),
    @ProtoNumber(15) val summary: CollectionSummaryReqPb? = null,
    @ProtoNumber(16) val isFavorite: Boolean,
    @ProtoNumber(17) val extTime: Long,
    @ProtoNumber(18) val shareUrl: String,
    @ProtoNumber(19) val shareStatus: Int,
    @ProtoNumber(20) val customGroupId: Int,
    @ProtoNumber(21) val securityBeat: Int,
    @ProtoNumber(506) val qzoneUgcKey: String,
)

@Serializable
internal class CollectionTextContentReqPb(
    @ProtoNumber(1) val data: String,
    @ProtoNumber(2) val hasEmoji: Boolean,
)

@Serializable
internal class CollectionAudioContentReqPb(
    @ProtoNumber(1) val data: ByteArray,
)

@Serializable
internal class CollectionEmptyContentReqPb

@Serializable
internal class CollectionRichMediaContentReqPb(
    @ProtoNumber(2) val rawData: String,
    @ProtoNumber(3) val bizDataList: List<String> = emptyList(),
    @ProtoNumber(4) val picList: List<CollectionPicInfoReqPb> = emptyList(),
    @ProtoNumber(5) val fileList: List<CollectionFileInfoReqPb> = emptyList(),
)

@Serializable
internal class CollectionContentReqPb(
    @ProtoNumber(1) val textContent: CollectionTextContentReqPb? = null,
    @ProtoNumber(4) val audioContent: CollectionAudioContentReqPb? = null,
    @ProtoNumber(7) val locationContent: CollectionEmptyContentReqPb? = null,
    @ProtoNumber(8) val richMediaContent: CollectionRichMediaContentReqPb? = null,
)
