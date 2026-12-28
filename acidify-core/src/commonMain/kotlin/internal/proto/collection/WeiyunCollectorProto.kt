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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$MsgHead
@Serializable
internal class WeiyunMsgHeadReq(
    @ProtoNumber(1) val uin: Long,
    @ProtoNumber(2) val seq: Int,
    @ProtoNumber(3) val type: Int,
    @ProtoNumber(4) val cmd: Int,
    @ProtoNumber(5) val appId: Int,
    @ProtoNumber(6) val version: Int,
    @ProtoNumber(7) val netType: Int,
    @ProtoNumber(8) val clientIp: String? = null,
    @ProtoNumber(9) val encrypt: Int? = null,
    @ProtoNumber(10) val loginType: Int,
    @ProtoNumber(11) val loginKey: String,
    @ProtoNumber(14) val majorVersion: Int,
    @ProtoNumber(15) val minorVersion: Int,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$MsgHead
@Serializable
internal class WeiyunMsgHeadRsp(
    @ProtoNumber(2) val seq: Int = 0,
    @ProtoNumber(4) val cmd: Int = 0,
    @ProtoNumber(101) val retCode: Int = 0,
    @ProtoNumber(102) val retMsg: String = "",
    @ProtoNumber(103) val promptMsg: String = "",
    @ProtoNumber(111) val totalSpace: Long = 0L,
    @ProtoNumber(112) val usedSpace: Long = 0L,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$MsgBody
@Serializable
internal class WeiyunMsgBodyReq(
    @ProtoNumber(1) val reqMsgBody: WeiyunReqMsgBody,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$MsgBody
@Serializable
internal class WeiyunMsgBodyRsp(
    @ProtoNumber(2) val rspMsgBody: WeiyunRspMsgBody? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$ReqMsgBody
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$RspMsgBody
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$GetCollectionListMsgReq
@Serializable
internal class GetCollectionListReq(
    @ProtoNumber(1) val type: Int,
    @ProtoNumber(2) val bid: Int,
    @ProtoNumber(3) val category: Int,
    @ProtoNumber(4) val startTime: Long,
    @ProtoNumber(5) val orderType: Int,
    @ProtoNumber(6) val startPos: Long,
    @ProtoNumber(7) val count: Int,
    @ProtoNumber(8) val syncPolicy: Int,
    @ProtoNumber(9) val reqSource: Int,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$GetCollectionListMsgRsp
@Serializable
internal class GetCollectionListRsp(
    @ProtoNumber(1) val items: List<CollectionInfoPb> = emptyList(),
    @ProtoNumber(2) val totalCount: Int = 0,
    @ProtoNumber(3) val result: Int = 0,
)

// ======== cmd 20001: GetCollectionContent ========

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$GetCollectionContentMsgReq
@Serializable
internal class GetCollectionContentReq(
    @ProtoNumber(1) val cidList: List<String>,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$GetCollectionContentMsgRsp
@Serializable
internal class GetCollectionContentRsp(
    @ProtoNumber(1) val contents: List<CollectionContentPb> = emptyList(),
)

// ======== cmd 20013: GetCollectionFullInfo ========

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$GetCollectionFullInfoMsgReq
@Serializable
internal class GetCollectionFullInfoReq(
    @ProtoNumber(1) val cidList: List<String>,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$GetCollectionFullInfoMsgRsp
@Serializable
internal class GetCollectionFullInfoRsp(
    @ProtoNumber(1) val entries: List<CollectionFullInfoEntryPb> = emptyList(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$CollectionFullInfo
@Serializable
internal class CollectionFullInfoEntryPb(
    @ProtoNumber(1) val info: CollectionInfoPb? = null,
    @ProtoNumber(2) val content: CollectionContentPb? = null,
)

// ======== cmd 20014: ApplyDownloadFile ========

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$ApplyDownloadFileMsgReq
@Serializable
internal class ApplyDownloadFileReq(
    @ProtoNumber(1) val cid: String,
    @ProtoNumber(2) val fileInfo: CollectionFileInfoReqPb,
    @ProtoNumber(3) val needThumb: Boolean,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$ApplyDownloadFileMsgRsp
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$DownloadControl
@Serializable
internal class DownloadControlPb(
    @ProtoNumber(1) val allowDownload: Int = 0,
    @ProtoNumber(2) val dangerLevel: Int = 0,
    @ProtoNumber(3) val renameFile: Int = 0,
    @ProtoNumber(4) val message: String = "",
)

// ======== cmd 20020: GetCollectorUserInfo ========

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$GetCollectorUserInfoReq
@Serializable
internal class GetCollectorUserInfoReq(
    @ProtoNumber(1) val flag: Int,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$GetCollectorUserInfoRsp
@Serializable
internal class GetCollectorUserInfoRsp(
    @ProtoNumber(1) val totalSpace: Long = 0L,
    @ProtoNumber(2) val usedSpace: Long = 0L,
)

// ======== cmd 20021: GetCustomGroup ========

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$GetCustomGroupMsgReq
@Serializable
internal class GetCustomGroupReq(
    @ProtoNumber(1) val modifyGroupIdTime: Long,
    @ProtoNumber(2) val modifyGroupTime: Long,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$GetCustomGroupMsgRsp
@Serializable
internal class GetCustomGroupRsp(
    @ProtoNumber(1) val modifyGroupIdTime: Long = 0L,
    @ProtoNumber(2) val totalCount: Int = 0,
    @ProtoNumber(3) val modifyGroupTime: Long = 0L,
    @ProtoNumber(4) val groups: List<CollectionCustomGroupPb> = emptyList(),
    @ProtoNumber(5) val maxGroupCount: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$CustomGroupInfo
@Serializable
internal class CollectionCustomGroupPb(
    @ProtoNumber(1) val groupId: Int = 0,
    @ProtoNumber(2) val name: String = "",
    @ProtoNumber(3) val createTime: Long = 0L,
    @ProtoNumber(4) val modifyTime: Long = 0L,
    @ProtoNumber(5) val totalCount: Int = 0,
)

// ======== cmd 20026: GetCollectionGroupList ========

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$GetCollectionGroupListMsgReq
@Serializable
internal class GetCollectionGroupListReq(
    @ProtoNumber(1) val startTime: Long,
    @ProtoNumber(2) val orderType: Int,
    @ProtoNumber(3) val count: Int,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$GetCollectionGroupListMsgRsp
@Serializable
internal class GetCollectionGroupListRsp(
    @ProtoNumber(1) val items: List<CollectionGroupMappingPb> = emptyList(),
    @ProtoNumber(2) val totalCount: Int = 0,
    @ProtoNumber(3) val result: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$CollectionGroupIdInfo
@Serializable
internal class CollectionGroupMappingPb(
    @ProtoNumber(1) val cid: String = "",
    @ProtoNumber(2) val groupId: Int = 0,
    @ProtoNumber(3) val modifyTime: Long = 0L,
)

// ======== cmd 20002: DelCollection ========

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$DelCollectionMsgReq
@Serializable
internal class DelCollectionReq(
    @ProtoNumber(1) val cidList: List<String>,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$DelCollectionMsgRsp
@Serializable
internal class DelCollectionRsp(
    @ProtoNumber(1) val results: List<Int> = emptyList(),
)

// ======== cmd 20006: AddAudioCollection ========

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$AddAudioCollectionMsgReq
@Serializable
internal class AddAudioCollectionReq(
    @ProtoNumber(1) val commonInfo: CollectionCommonInfoReqPb,
    @ProtoNumber(2) val audioSummary: CollectionAudioSummaryReqPb,
    @ProtoNumber(3) val audioContent: CollectionAudioContentReqPb,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$AddAudioCollectionMsgRsp
@Serializable
internal class AddAudioCollectionRsp(
    @ProtoNumber(1) val cid: String = "",
    @ProtoNumber(2) val collectTime: Long = 0L,
)

// ======== cmd 20007: AddFileCollection ========

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$AddFileCollectionMsgReq
@Serializable
internal class AddFileCollectionReq(
    @ProtoNumber(1) val commonInfo: CollectionCommonInfoReqPb,
    @ProtoNumber(2) val fileSummary: CollectionFileSummaryReqPb,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$AddFileCollectionMsgRsp
@Serializable
internal class AddFileCollectionRsp(
    @ProtoNumber(1) val cid: String = "",
    @ProtoNumber(2) val collectTime: Long = 0L,
)

// ======== cmd 20009: AddRichMediaCollection ========

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$AddRichMediaCollectionMsgReq
@Serializable
internal class AddRichMediaCollectionReq(
    @ProtoNumber(1) val commonInfo: CollectionCommonInfoReqPb,
    @ProtoNumber(2) val richMediaSummary: CollectionRichMediaSummaryReqPb,
    @ProtoNumber(3) val richMediaContent: CollectionRichMediaContentReqPb,
    @ProtoNumber(4) val needShareUrl: Boolean,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$AddRichMediaCollectionMsgRsp
@Serializable
internal class AddRichMediaCollectionRsp(
    @ProtoNumber(1) val cid: String = "",
    @ProtoNumber(2) val collectTime: Long = 0L,
    @ProtoNumber(3) val shareUrl: String = "",
)

// ======== cmd 20010: FastUploadResource ========

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$FastUploadResourceMsgReq
@Serializable
internal class FastUploadResourceReq(
    @ProtoNumber(1) val picList: List<CollectionPicInfoReqPb> = emptyList(),
    @ProtoNumber(2) val fileList: List<CollectionFileInfoReqPb> = emptyList(),
    @ProtoNumber(3) val hostFlag: Int,
    @ProtoNumber(4) val httpsFlag: Int,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$FastUploadResourceMsgRsp
@Serializable
internal class FastUploadResourceRsp(
    @ProtoNumber(1) val picList: List<FastUploadPicRspPb> = emptyList(),
    @ProtoNumber(2) val fileList: List<FastUploadFileRspPb> = emptyList(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$FastUploadPicResult
@Serializable
internal class FastUploadPicRspPb(
    @ProtoNumber(1) val status: Int = 0,
    @ProtoNumber(2) val picInfo: CollectionPicInfoPb? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$FastUploadFileResult
@Serializable
internal class FastUploadFileRspPb(
    @ProtoNumber(1) val status: Int = 0,
    @ProtoNumber(2) val fileInfo: CollectionFileInfoPb? = null,
    @ProtoNumber(3) val uploadInfo: UploadFileInfoPb? = null,
    @ProtoNumber(4) val notRetransmission: Int = 0,
    @ProtoNumber(5) val errMsg: String = "",
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$UploadFileInfo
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

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$ModCollectionMsgReq
@Serializable
internal class ModCollectionReq(
    @ProtoNumber(1) val info: CollectionInfoReqPb,
    @ProtoNumber(2) val content: CollectionContentReqPb,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$ModCollectionMsgRsp
@Serializable
internal class ModCollectionRsp(
    @ProtoNumber(1) val modifyTime: Long = 0L,
)

// ======== cmd 20028: AddVideoCollection ========

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$AddVideoCollectionMsgReq
@Serializable
internal class AddVideoCollectionReq(
    @ProtoNumber(1) val commonInfo: CollectionCommonInfoReqPb,
    @ProtoNumber(2) val videoSummary: CollectionVideoSummaryReqPb,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.qqfav.protocal.WeiyunCommonMessage$AddVideoCollectionMsgRsp
@Serializable
internal class AddVideoCollectionRsp(
    @ProtoNumber(1) val cid: String = "",
    @ProtoNumber(2) val collectTime: Long = 0L,
)
