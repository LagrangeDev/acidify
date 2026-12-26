package org.ntqqrev.acidify.internal.proto.collection

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

internal object WeiyunCollectorCmd {
    const val GET_COLLECTION_LIST: Int = 20000
    const val GET_COLLECTION_CONTENT: Int = 20001
    const val DEL_COLLECTION: Int = 20002
    const val ADD_LINK_COLLECTION: Int = 20004
    const val ADD_AUDIO_COLLECTION: Int = 20006
    const val ADD_FILE_COLLECTION: Int = 20007
    const val ADD_LOCATION_COLLECTION: Int = 20008
    const val ADD_RICH_MEDIA_COLLECTION: Int = 20009
    const val FAST_UPLOAD_RESOURCE: Int = 20010
    const val MOD_COLLECTION: Int = 20012
    const val GET_COLLECTION_FULL_INFO: Int = 20013
    const val APPLY_DOWNLOAD_FILE: Int = 20014
    const val GET_USER_INFO: Int = 20020
    const val GET_CUSTOM_GROUP: Int = 20021
    const val GET_COLLECTION_GROUP_LIST: Int = 20026
    const val ADD_VIDEO_COLLECTION: Int = 20028
}

/**
 * Weiyun request head (`EncodeWeiyunMsgHead` in `weiyun_codec.cc`).
 * Request fields intentionally omit default values so zero values are never elided on the wire.
 */
@Serializable
internal class WeiyunMsgHeadReq(
    @ProtoNumber(1) val uin: Long,
    @ProtoNumber(2) val seq: Int,
    @ProtoNumber(3) val type: Int,
    @ProtoNumber(4) val cmd: Int,
    @ProtoNumber(5) val appId: Int,
    @ProtoNumber(6) val version: Int,
    @ProtoNumber(7) val netType: Int,
    @ProtoNumber(10) val loginType: Int,
    @ProtoNumber(11) val loginKey: String,
    @ProtoNumber(14) val majorVersion: Int,
    @ProtoNumber(15) val minorVersion: Int,
)

/**
 * Weiyun response head (`OnRequestResponse` in `collection_request_worker.cc`).
 */
@Serializable
internal class WeiyunMsgHeadRsp(
    @ProtoNumber(101) val retCode: Int = 0,
    @ProtoNumber(102) val retMsg: String = "",
    @ProtoNumber(103) val promptMsg: String = "",
)

@Serializable
internal class WeiyunMsgBodyReq(
    @ProtoNumber(1) val reqMsgBody: WeiyunReqMsgBody,
)

@Serializable
internal class WeiyunMsgBodyRsp(
    @ProtoNumber(2) val rspMsgBody: WeiyunRspMsgBody? = null,
)

@Serializable
internal class WeiyunReqMsgBody(
    @ProtoNumber(WeiyunCollectorCmd.GET_COLLECTION_LIST)
    val getCollectionList: GetCollectionListReq? = null,
    @ProtoNumber(WeiyunCollectorCmd.GET_COLLECTION_CONTENT)
    val getCollectionContent: GetCollectionContentReq? = null,
    @ProtoNumber(WeiyunCollectorCmd.DEL_COLLECTION)
    val delCollection: DelCollectionReq? = null,
    @ProtoNumber(WeiyunCollectorCmd.ADD_AUDIO_COLLECTION)
    val addAudioCollection: AddAudioCollectionReq? = null,
    @ProtoNumber(WeiyunCollectorCmd.ADD_FILE_COLLECTION)
    val addFileCollection: AddFileCollectionReq? = null,
    @ProtoNumber(WeiyunCollectorCmd.ADD_RICH_MEDIA_COLLECTION)
    val addRichMediaCollection: AddRichMediaCollectionReq? = null,
    @ProtoNumber(WeiyunCollectorCmd.FAST_UPLOAD_RESOURCE)
    val fastUploadResource: FastUploadResourceReq? = null,
    @ProtoNumber(WeiyunCollectorCmd.MOD_COLLECTION)
    val modCollection: ModCollectionReq? = null,
    @ProtoNumber(WeiyunCollectorCmd.GET_COLLECTION_FULL_INFO)
    val getCollectionFullInfo: GetCollectionFullInfoReq? = null,
    @ProtoNumber(WeiyunCollectorCmd.APPLY_DOWNLOAD_FILE)
    val applyDownloadFile: ApplyDownloadFileReq? = null,
    @ProtoNumber(WeiyunCollectorCmd.GET_USER_INFO)
    val getUserInfo: GetCollectorUserInfoReq? = null,
    @ProtoNumber(WeiyunCollectorCmd.GET_CUSTOM_GROUP)
    val getCustomGroup: GetCustomGroupReq? = null,
    @ProtoNumber(WeiyunCollectorCmd.GET_COLLECTION_GROUP_LIST)
    val getCollectionGroupList: GetCollectionGroupListReq? = null,
    @ProtoNumber(WeiyunCollectorCmd.ADD_VIDEO_COLLECTION)
    val addVideoCollection: AddVideoCollectionReq? = null,
)

@Serializable
internal class WeiyunRspMsgBody(
    @ProtoNumber(WeiyunCollectorCmd.GET_COLLECTION_LIST)
    val getCollectionList: GetCollectionListRsp? = null,
    @ProtoNumber(WeiyunCollectorCmd.GET_COLLECTION_CONTENT)
    val getCollectionContent: GetCollectionContentRsp? = null,
    @ProtoNumber(WeiyunCollectorCmd.DEL_COLLECTION)
    val delCollection: DelCollectionRsp? = null,
    @ProtoNumber(WeiyunCollectorCmd.ADD_AUDIO_COLLECTION)
    val addAudioCollection: AddAudioCollectionRsp? = null,
    @ProtoNumber(WeiyunCollectorCmd.ADD_FILE_COLLECTION)
    val addFileCollection: AddFileCollectionRsp? = null,
    @ProtoNumber(WeiyunCollectorCmd.ADD_RICH_MEDIA_COLLECTION)
    val addRichMediaCollection: AddRichMediaCollectionRsp? = null,
    @ProtoNumber(WeiyunCollectorCmd.FAST_UPLOAD_RESOURCE)
    val fastUploadResource: FastUploadResourceRsp? = null,
    @ProtoNumber(WeiyunCollectorCmd.MOD_COLLECTION)
    val modCollection: ModCollectionRsp? = null,
    @ProtoNumber(WeiyunCollectorCmd.GET_COLLECTION_FULL_INFO)
    val getCollectionFullInfo: GetCollectionFullInfoRsp? = null,
    @ProtoNumber(WeiyunCollectorCmd.APPLY_DOWNLOAD_FILE)
    val applyDownloadFile: ApplyDownloadFileRsp? = null,
    @ProtoNumber(WeiyunCollectorCmd.GET_USER_INFO)
    val getUserInfo: GetCollectorUserInfoRsp? = null,
    @ProtoNumber(WeiyunCollectorCmd.GET_CUSTOM_GROUP)
    val getCustomGroup: GetCustomGroupRsp? = null,
    @ProtoNumber(WeiyunCollectorCmd.GET_COLLECTION_GROUP_LIST)
    val getCollectionGroupList: GetCollectionGroupListRsp? = null,
    @ProtoNumber(WeiyunCollectorCmd.ADD_VIDEO_COLLECTION)
    val addVideoCollection: AddVideoCollectionRsp? = null,
)

// ======== cmd 20000: GetCollectionList ========

@Serializable
internal class GetCollectionListReq(
    @ProtoNumber(1) val type: Int,
    @ProtoNumber(2) val category: Int,
    @ProtoNumber(3) val filter: Int,
    @ProtoNumber(4) val startTime: Long,
    @ProtoNumber(5) val orderType: Int,
    @ProtoNumber(6) val endTime: Long,
    @ProtoNumber(7) val count: Int,
    @ProtoNumber(8) val reqSource: Int,
    @ProtoNumber(9) val status: Int,
)

@Serializable
internal class GetCollectionListRsp(
    @ProtoNumber(1) val items: List<CollectionInfoPb> = emptyList(),
    @ProtoNumber(2) val totalCount: Int = 0,
    @ProtoNumber(3) val result: Int = 0,
)

// ======== cmd 20001: GetCollectionContent ========

@Serializable
internal class GetCollectionContentReq(
    @ProtoNumber(1) val cidList: List<String>,
)

@Serializable
internal class GetCollectionContentRsp(
    @ProtoNumber(1) val contents: List<CollectionContentPb> = emptyList(),
)

// ======== cmd 20013: GetCollectionFullInfo ========

@Serializable
internal class GetCollectionFullInfoReq(
    @ProtoNumber(1) val cidList: List<String>,
)

@Serializable
internal class GetCollectionFullInfoRsp(
    @ProtoNumber(1) val entries: List<CollectionFullInfoEntryPb> = emptyList(),
)

@Serializable
internal class CollectionFullInfoEntryPb(
    @ProtoNumber(1) val info: CollectionInfoPb? = null,
    @ProtoNumber(2) val content: CollectionContentPb? = null,
)

// ======== cmd 20014: ApplyDownloadFile ========

@Serializable
internal class ApplyDownloadFileReq(
    @ProtoNumber(1) val cid: String,
    @ProtoNumber(2) val fileInfo: CollectionFileInfoReqPb,
    @ProtoNumber(3) val needThumb: Boolean,
)

@Serializable
internal class ApplyDownloadFileRsp(
    @ProtoNumber(1) val downloadEncryptUrl: ByteArray = byteArrayOf(),
    @ProtoNumber(2) val downloadIp: String = "",
    @ProtoNumber(3) val downloadPort: Int = 0,
    @ProtoNumber(4) val cookieName: String = "",
    @ProtoNumber(5) val cookieValue: String = "",
    @ProtoNumber(6) val downloadControl: DownloadControlPb? = null,
    @ProtoNumber(7) val httpsDownloadHost: String = "",
    @ProtoNumber(8) val httpsDownloadPort: Int = 0,
)

@Serializable
internal class DownloadControlPb(
    @ProtoNumber(1) val allowDownload: Int = 0,
    @ProtoNumber(2) val flag2: Int = 0,
    @ProtoNumber(3) val flag3: Int = 0,
    @ProtoNumber(4) val message: String = "",
)

// ======== cmd 20020: GetCollectorUserInfo ========

@Serializable
internal class GetCollectorUserInfoReq(
    @ProtoNumber(1) val flag: Int,
)

@Serializable
internal class GetCollectorUserInfoRsp(
    @ProtoNumber(1) val totalSpace: Long = 0L,
    @ProtoNumber(2) val usedSpace: Long = 0L,
)

// ======== cmd 20021: GetCustomGroup ========

@Serializable
internal class GetCustomGroupReq(
    @ProtoNumber(1) val modifyGroupIdTime: Int,
    @ProtoNumber(2) val modifyGroupTime: Int,
)

@Serializable
internal class GetCustomGroupRsp(
    @ProtoNumber(1) val flag1: Int = 0,
    @ProtoNumber(2) val modifyGroupTime: Int = 0,
    @ProtoNumber(3) val modifyGroupIdTime: Int = 0,
    @ProtoNumber(4) val groups: List<CollectionCustomGroupPb> = emptyList(),
    @ProtoNumber(5) val flag5: Int = 0,
)

@Serializable
internal class CollectionCustomGroupPb(
    @ProtoNumber(1) val groupId: Int = 0,
    @ProtoNumber(2) val name: String = "",
    @ProtoNumber(3) val createTime: Int = 0,
    @ProtoNumber(4) val modifyTime: Int = 0,
    @ProtoNumber(5) val totalCount: Int = 0,
)

// ======== cmd 20026: GetCollectionGroupList ========

@Serializable
internal class GetCollectionGroupListReq(
    @ProtoNumber(1) val startTime: Int,
    @ProtoNumber(2) val flag: Int,
    @ProtoNumber(3) val count: Int,
)

@Serializable
internal class GetCollectionGroupListRsp(
    @ProtoNumber(1) val items: List<CollectionGroupMappingPb> = emptyList(),
    @ProtoNumber(2) val nextTime: Int = 0,
    @ProtoNumber(3) val hasMore: Int = 0,
)

@Serializable
internal class CollectionGroupMappingPb(
    @ProtoNumber(1) val cid: String = "",
    @ProtoNumber(2) val groupId: Int = 0,
    @ProtoNumber(3) val modifyTime: Int = 0,
)

// ======== cmd 20002: DelCollection ========

@Serializable
internal class DelCollectionReq(
    @ProtoNumber(1) val cidList: List<String>,
)

@Serializable
internal class DelCollectionRsp(
    @ProtoNumber(1) val results: List<Int> = emptyList(),
)

// ======== cmd 20006: AddAudioCollection ========

@Serializable
internal class AddAudioCollectionReq(
    @ProtoNumber(1) val commonInfo: CollectionCommonInfoReqPb,
    @ProtoNumber(2) val audioSummary: CollectionAudioSummaryReqPb,
    @ProtoNumber(3) val audioContent: CollectionAudioContentReqPb,
)

@Serializable
internal class AddAudioCollectionRsp(
    @ProtoNumber(1) val cid: String = "",
    @ProtoNumber(2) val modifyTime: Long = 0L,
)

// ======== cmd 20007: AddFileCollection ========

@Serializable
internal class AddFileCollectionReq(
    @ProtoNumber(1) val commonInfo: CollectionCommonInfoReqPb,
    @ProtoNumber(2) val fileSummary: CollectionFileSummaryReqPb,
)

@Serializable
internal class AddFileCollectionRsp(
    @ProtoNumber(1) val cid: String = "",
    @ProtoNumber(2) val modifyTime: Long = 0L,
)

// ======== cmd 20009: AddRichMediaCollection ========

@Serializable
internal class AddRichMediaCollectionReq(
    @ProtoNumber(1) val commonInfo: CollectionCommonInfoReqPb,
    @ProtoNumber(2) val richMediaSummary: CollectionRichMediaSummaryReqPb,
    @ProtoNumber(3) val richMediaContent: CollectionRichMediaContentReqPb,
    @ProtoNumber(4) val needShareUrl: Boolean,
)

@Serializable
internal class AddRichMediaCollectionRsp(
    @ProtoNumber(1) val cid: String = "",
    @ProtoNumber(2) val modifyTime: Long = 0L,
    @ProtoNumber(3) val shareUrl: String = "",
)

// ======== cmd 20010: FastUploadResource ========

@Serializable
internal class FastUploadResourceReq(
    @ProtoNumber(1) val picList: List<CollectionPicInfoReqPb> = emptyList(),
    @ProtoNumber(2) val fileList: List<CollectionFileInfoReqPb> = emptyList(),
    @ProtoNumber(3) val flag3: Int,
    @ProtoNumber(4) val flag4: Int,
)

@Serializable
internal class FastUploadResourceRsp(
    @ProtoNumber(1) val picList: List<FastUploadPicRspPb> = emptyList(),
    @ProtoNumber(2) val fileList: List<FastUploadFileRspPb> = emptyList(),
)

@Serializable
internal class FastUploadPicRspPb(
    @ProtoNumber(1) val status: Int = 0,
    @ProtoNumber(2) val picInfo: CollectionPicInfoPb? = null,
)

@Serializable
internal class FastUploadFileRspPb(
    @ProtoNumber(1) val status: Int = 0,
    @ProtoNumber(2) val fileInfo: CollectionFileInfoPb? = null,
    @ProtoNumber(3) val uploadInfo: UploadFileInfoPb? = null,
    @ProtoNumber(4) val retCode: Int = 0,
    @ProtoNumber(5) val errMsg: String = "",
)

@Serializable
internal class UploadFileInfoPb(
    @ProtoNumber(1) val fid: String = "",
    @ProtoNumber(2) val checksum: ByteArray = byteArrayOf(),
    @ProtoNumber(3) val checkKey: ByteArray = byteArrayOf(),
    @ProtoNumber(4) val httpHost: String = "",
    @ProtoNumber(5) val httpPort: Int = 0,
    @ProtoNumber(6) val httpsHost: String = "",
    @ProtoNumber(7) val httpsPort: Int = 0,
)

// ======== cmd 20012: ModCollection ========

@Serializable
internal class ModCollectionReq(
    @ProtoNumber(1) val info: CollectionInfoReqPb,
    @ProtoNumber(2) val content: CollectionContentReqPb,
)

@Serializable
internal class ModCollectionRsp(
    @ProtoNumber(1) val modifyTime: Long = 0L,
)

// ======== cmd 20028: AddVideoCollection ========

@Serializable
internal class AddVideoCollectionReq(
    @ProtoNumber(1) val commonInfo: CollectionCommonInfoReqPb,
    @ProtoNumber(2) val videoSummary: CollectionVideoSummaryReqPb,
)

@Serializable
internal class AddVideoCollectionRsp(
    @ProtoNumber(1) val cid: String = "",
    @ProtoNumber(2) val modifyTime: Long = 0L,
)
