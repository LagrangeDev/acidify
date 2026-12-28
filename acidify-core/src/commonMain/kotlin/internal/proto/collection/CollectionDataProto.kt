package org.ntqqrev.acidify.internal.proto.collection

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$Collection
@Serializable
internal class CollectionInfoPb(
    @ProtoNumber(1) val cid: String = "",
    @ProtoNumber(2) val type: Int = 0,
    @ProtoNumber(3) val status: Int = 0,
    @ProtoNumber(4) val author: CollectionAuthorPb = CollectionAuthorPb(),
    @ProtoNumber(5) val bid: Int = 0,
    @ProtoNumber(6) val srcAppId: Int = 0,
    @ProtoNumber(7) val srcAppVer: String = "",
    @ProtoNumber(8) val category: Int = 0,
    @ProtoNumber(9) val createTime: Long = 0L,
    @ProtoNumber(10) val collectTime: Long = 0L,
    @ProtoNumber(11) val modifyTime: Long = 0L,
    @ProtoNumber(12) val sequence: Long = 0L,
    @ProtoNumber(13) val bizKey: String = "",
    @ProtoNumber(14) val bizDataList: List<String> = emptyList(),
    @ProtoNumber(15) val summary: CollectionSummaryPb? = null,
    @ProtoNumber(16) val isFavorite: Boolean = false,
    @ProtoNumber(17) val starTime: Long = 0L,
    @ProtoNumber(18) val shareUrl: String = "",
    @ProtoNumber(19) val originalAppId: Int = 0,
    @ProtoNumber(20) val customGroupId: Int = 0,
    @ProtoNumber(21) val securityBeat: Int = 0,
    @ProtoNumber(506) val qzoneUgcKey: String = "",
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$Author
@Serializable
internal class CollectionAuthorPb(
    @ProtoNumber(1) val type: Int = 0,
    @ProtoNumber(2) val numId: Long = 0L,
    @ProtoNumber(3) val strId: String = "",
    @ProtoNumber(4) val groupId: Long = 0L,
    @ProtoNumber(5) val groupName: String = "",
    @ProtoNumber(6) val uid: String = "",
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$PicInfo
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$FileInfo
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$FileInfo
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$CollectionSummary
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$TextSummary
@Serializable
internal class CollectionTextSummaryPb(
    @ProtoNumber(1) val brief: String = "",
    @ProtoNumber(2) val hasEmoji: Boolean = false,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$LinkSummary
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$GallerySummary
@Serializable
internal class CollectionGallerySummaryPb(
    @ProtoNumber(1) val picList: List<CollectionPicInfoPb> = emptyList(),
    @ProtoNumber(2) val notes: String = "",
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$AudioSummary
@Serializable
internal class CollectionAudioSummaryPb(
    @ProtoNumber(1) val duration: Int = 0,
    @ProtoNumber(2) val stt: String = "",
    @ProtoNumber(3) val note: String = "",
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$VideoSummary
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$FileSummary
@Serializable
internal class CollectionFileSummaryPb(
    @ProtoNumber(1) val fileInfo: CollectionFileInfoPb? = null,
    @ProtoNumber(2) val srcFileInfo: CollectionFileInfoPb? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$LocationSummary
@Serializable
internal class CollectionLocationSummaryPb(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val latitude: Double = 0.0,
    @ProtoNumber(3) val longitude: Double = 0.0,
    @ProtoNumber(4) val altitude: Double = 0.0,
    @ProtoNumber(5) val address: String = "",
    @ProtoNumber(6) val note: String = "",
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$RichMediaSummary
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$CollectionContent
@Serializable
internal class CollectionContentPb(
    @ProtoNumber(1) val textContent: CollectionTextContentPb? = null,
    @ProtoNumber(4) val audioContent: CollectionAudioContentPb? = null,
    @ProtoNumber(8) val richMediaContent: CollectionRichMediaContentPb? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$TextContent
@Serializable
internal class CollectionTextContentPb(
    @ProtoNumber(1) val data: String = "",
    @ProtoNumber(2) val hasEmoji: Boolean = false,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$AudioContent
@Serializable
internal class CollectionAudioContentPb(
    @ProtoNumber(1) val data: ByteArray = byteArrayOf(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$RichMediaContent
@Serializable
internal class CollectionRichMediaContentPb(
    @ProtoNumber(1) val richMedia: CollectionRichMediaPb? = null,
    @ProtoNumber(2) val rawData: String = "",
    @ProtoNumber(3) val bizDataList: List<String> = emptyList(),
    @ProtoNumber(4) val picList: List<CollectionPicInfoPb> = emptyList(),
    @ProtoNumber(5) val fileList: List<CollectionFileInfoPb> = emptyList(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$RichMedia
@Serializable
internal class CollectionRichMediaPb(
    @ProtoNumber(1) val sections: List<CollectionRichMediaSectionPb> = emptyList(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$Section
@Serializable
internal class CollectionRichMediaSectionPb(
    @ProtoNumber(1) val items: List<CollectionRichMediaItemPb> = emptyList(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$Item
@Serializable
internal class CollectionRichMediaItemPb(
    @ProtoNumber(1) val type: Int = 0,
    @ProtoNumber(2) val paragraph: CollectionParagraphPb? = null,
    @ProtoNumber(3) val anchor: CollectionAnchorPb? = null,
    @ProtoNumber(4) val picInfo: CollectionPicInfoPb? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$Paragraph
@Serializable
internal class CollectionParagraphPb(
    @ProtoNumber(1) val text: String = "",
    @ProtoNumber(2) val style: CollectionStylePb? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$Anchor
@Serializable
internal class CollectionAnchorPb(
    @ProtoNumber(1) val url: String = "",
    @ProtoNumber(2) val desc: String = "",
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$Style
@Serializable
internal class CollectionStylePb(
    @ProtoNumber(1) val color: String = "",
    @ProtoNumber(2) val fontFamily: String = "",
    @ProtoNumber(3) val fontWeight: String = "",
    @ProtoNumber(4) val fontSize: String = "",
)

// ======== Outgoing Write Request PB Models (no zero-value defaults for proto2 safety) ========

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$Author
@Serializable
internal class CollectionAuthorReqPb(
    @ProtoNumber(1) val type: Int,
    @ProtoNumber(2) val numId: Long,
    @ProtoNumber(3) val strId: String,
    @ProtoNumber(4) val groupId: Long,
    @ProtoNumber(5) val groupName: String,
    @ProtoNumber(6) val uid: String,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$PicInfo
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$CollectCommonInfo
@Serializable
internal class CollectionCommonInfoReqPb(
    @ProtoNumber(1) val bid: Int,
    @ProtoNumber(2) val category: Int,
    @ProtoNumber(3) val author: CollectionAuthorReqPb,
    @ProtoNumber(4) val createTime: Long,
    @ProtoNumber(5) val sequence: Long,
    @ProtoNumber(6) val bizKey: String,
    @ProtoNumber(7) val bizDataList: List<String> = emptyList(),
    @ProtoNumber(8) val shareUrl: String? = null,
    @ProtoNumber(9) val originalAppId: Int,
    @ProtoNumber(10) val customGroupId: Int,
    @ProtoNumber(506) val modifyTime: Long? = null,
    @ProtoNumber(507) val qzoneUgcKey: String,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$TextSummary
@Serializable
internal class CollectionTextSummaryReqPb(
    @ProtoNumber(1) val brief: String,
    @ProtoNumber(2) val hasEmoji: Boolean,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$LinkSummary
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$GallerySummary
@Serializable
internal class CollectionGallerySummaryReqPb(
    @ProtoNumber(1) val picList: List<CollectionPicInfoReqPb> = emptyList(),
    @ProtoNumber(2) val notes: String,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$AudioSummary
@Serializable
internal class CollectionAudioSummaryReqPb(
    @ProtoNumber(1) val duration: Int,
    @ProtoNumber(2) val stt: String,
    @ProtoNumber(3) val note: String,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$VideoSummary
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$FileSummary
@Serializable
internal class CollectionFileSummaryReqPb(
    @ProtoNumber(1) val fileInfo: CollectionFileInfoReqPb? = null,
    @ProtoNumber(2) val srcFileInfo: CollectionFileInfoReqPb? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$LocationSummary
@Serializable
internal class CollectionLocationSummaryReqPb(
    @ProtoNumber(1) val name: String,
    @ProtoNumber(2) val latitude: Double,
    @ProtoNumber(3) val longitude: Double,
    @ProtoNumber(4) val altitude: Double,
    @ProtoNumber(5) val address: String,
    @ProtoNumber(6) val note: String,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$RichMediaSummary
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$CollectionSummary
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$Collection
@Serializable
internal class CollectionInfoReqPb(
    @ProtoNumber(1) val cid: String,
    @ProtoNumber(2) val type: Int,
    @ProtoNumber(3) val status: Int,
    @ProtoNumber(4) val author: CollectionAuthorReqPb,
    @ProtoNumber(5) val bid: Int,
    @ProtoNumber(6) val srcAppId: Int,
    @ProtoNumber(7) val srcAppVer: String,
    @ProtoNumber(8) val category: Int,
    @ProtoNumber(9) val createTime: Long,
    @ProtoNumber(10) val collectTime: Long,
    @ProtoNumber(11) val modifyTime: Long,
    @ProtoNumber(12) val sequence: Long,
    @ProtoNumber(13) val bizKey: String,
    @ProtoNumber(14) val bizDataList: List<String> = emptyList(),
    @ProtoNumber(15) val summary: CollectionSummaryReqPb? = null,
    @ProtoNumber(16) val isFavorite: Boolean,
    @ProtoNumber(17) val starTime: Long,
    @ProtoNumber(18) val shareUrl: String,
    @ProtoNumber(19) val originalAppId: Int,
    @ProtoNumber(20) val customGroupId: Int,
    @ProtoNumber(21) val securityBeat: Int,
    @ProtoNumber(506) val qzoneUgcKey: String,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$TextContent
@Serializable
internal class CollectionTextContentReqPb(
    @ProtoNumber(1) val data: String,
    @ProtoNumber(2) val hasEmoji: Boolean,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$AudioContent
@Serializable
internal class CollectionAudioContentReqPb(
    @ProtoNumber(1) val data: ByteArray,
)

@Serializable
internal class CollectionEmptyContentReqPb

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$RichMediaContent
@Serializable
internal class CollectionRichMediaContentReqPb(
    @ProtoNumber(1) val richMedia: CollectionRichMediaPb? = null,
    @ProtoNumber(2) val rawData: String,
    @ProtoNumber(3) val bizDataList: List<String> = emptyList(),
    @ProtoNumber(4) val picList: List<CollectionPicInfoReqPb> = emptyList(),
    @ProtoNumber(5) val fileList: List<CollectionFileInfoReqPb> = emptyList(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$CollectionContent
@Serializable
internal class CollectionContentReqPb(
    @ProtoNumber(1) val textContent: CollectionTextContentReqPb? = null,
    @ProtoNumber(4) val audioContent: CollectionAudioContentReqPb? = null,
    @ProtoNumber(7) val locationContent: CollectionEmptyContentReqPb? = null,
    @ProtoNumber(8) val richMediaContent: CollectionRichMediaContentReqPb? = null,
)
