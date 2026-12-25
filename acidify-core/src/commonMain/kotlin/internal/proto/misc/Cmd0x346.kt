package org.ntqqrev.acidify.internal.proto.misc

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

/**
 * `cmd_0x346.ReqBody` for `OfflineFilleHandleSvr.pb_ftn_CMD_REQ_APPLY_DOWNLOAD-1200`.
 *
 * Request fields intentionally omit `= 0` defaults so proto2 zero/explicit fields are always encoded.
 */
@Serializable
internal class Cmd0x346ApplyDownloadReq(
    @ProtoNumber(1) val cmd: Int,
    @ProtoNumber(2) val seq: Int,
    @ProtoNumber(14) val applyDownloadReq: ApplyDownloadReq,
    @ProtoNumber(101) val businessId: Int,
    @ProtoNumber(102) val clientType: Int,
) {
    @Serializable
    internal class ApplyDownloadReq(
        @ProtoNumber(10) val uin: Long,
        @ProtoNumber(20) val uuid: ByteArray,
        @ProtoNumber(30) val ownerType: Int,
        @ProtoNumber(500) val extUinType: Int? = null,
    )
}

/**
 * `cmd_0x346.RspBody` for `OfflineFilleHandleSvr.pb_ftn_CMD_REQ_APPLY_DOWNLOAD-1200`.
 */
@Serializable
internal class Cmd0x346ApplyDownloadResp(
    @ProtoNumber(1) val cmd: Int = 0,
    @ProtoNumber(2) val seq: Int = 0,
    @ProtoNumber(14) val applyDownloadResp: ApplyDownloadResp = ApplyDownloadResp(),
) {
    @Serializable
    internal class ApplyDownloadResp(
        @ProtoNumber(10) val retCode: Int = 0,
        @ProtoNumber(20) val retMsg: String = "",
        @ProtoNumber(30) val downloadInfo: DownloadInfo = DownloadInfo(),
    )

    @Serializable
    internal class DownloadInfo(
        @ProtoNumber(10) val downloadKey: ByteArray = byteArrayOf(),
        @ProtoNumber(20) val downloadIp: String = "",
        @ProtoNumber(30) val downloadDomain: String = "",
        @ProtoNumber(40) val port: Int = 0,
        @ProtoNumber(50) val downloadUrl: String = "",
        @ProtoNumber(60) val downloadIpList: List<String> = emptyList(),
        @ProtoNumber(70) val cookie: String = "",
        @ProtoNumber(80) val httpsPort: Int = 0,
        @ProtoNumber(90) val httpsDomain: String = "",
        @ProtoNumber(110) val downloadDns: String = "",
    )
}

/**
 * `cmd_0x346.ApplyUploadReqV2` / `ApplyUploadReqV3` inner payload for Dataline FTN file upload.
 *
 * Fields intentionally omit `= 0` defaults so proto2 zero values (`uploadType = 0`, `totalSpace = 0L`)
 * are always encoded on the wire.
 */
@Serializable
internal class Cmd0x346ApplyUploadReqBody(
    @ProtoNumber(10) val senderUin: Long,
    @ProtoNumber(20) val recverUin: Long,
    @ProtoNumber(30) val fileSize: Long,
    @ProtoNumber(40) val fileName: String,
    @ProtoNumber(50) val md510MCheckSum: ByteArray,
    @ProtoNumber(60) val sha: ByteArray,
    @ProtoNumber(70) val localPath: String,
    @ProtoNumber(80) val uploadType: Int,
    @ProtoNumber(90) val totalSpace: Long,
)

/**
 * `cmd_0x346.ReqBody` for `OfflineFilleHandleSvr.pb_ftn_CMD_REQ_APPLY_UPLOAD_V2-1600` (`> 100 MB`, TriSHA-1).
 */
@Serializable
internal class Cmd0x346ApplyUploadV2Req(
    @ProtoNumber(1) val cmd: Int,
    @ProtoNumber(2) val seq: Int,
    @ProtoNumber(18) val applyUploadReq: Cmd0x346ApplyUploadReqBody,
    @ProtoNumber(101) val businessId: Int,
    @ProtoNumber(102) val clientType: Int,
)

/**
 * `cmd_0x346.ReqBody` for `OfflineFilleHandleSvr.pb_ftn_CMD_REQ_APPLY_UPLOAD_V3-1700` (`<= 100 MB`, full SHA-1).
 */
@Serializable
internal class Cmd0x346ApplyUploadV3Req(
    @ProtoNumber(1) val cmd: Int,
    @ProtoNumber(2) val seq: Int,
    @ProtoNumber(19) val applyUploadReq: Cmd0x346ApplyUploadReqBody,
    @ProtoNumber(101) val businessId: Int,
    @ProtoNumber(102) val clientType: Int,
)

/**
 * `cmd_0x346.ApplyUploadRspV2` inner response body (`f18`).
 */
@Serializable
internal class Cmd0x346ApplyUploadV2RespBody(
    @ProtoNumber(10) val retCode: Int = 0,
    @ProtoNumber(20) val retMsg: String = "",
    @ProtoNumber(30) val totalSpace: Long = 0L,
    @ProtoNumber(40) val usedSpace: Long = 0L,
    @ProtoNumber(50) val uploadedSize: Long = 0L,
    @ProtoNumber(60) val uploadIp: String = "",
    @ProtoNumber(70) val uploadDomain: String = "",
    @ProtoNumber(80) val uploadPort: Int = 0,
    @ProtoNumber(90) val uuid: ByteArray = byteArrayOf(),
    @ProtoNumber(100) val uploadKey: ByteArray = byteArrayOf(),
    @ProtoNumber(110) val boolFileExist: Long = 0L,
    @ProtoNumber(120) val packSize: Int = 0,
    @ProtoNumber(130) val uploadIpList: List<String> = emptyList(),
    @ProtoNumber(140) val uploadMethod: Int = 0,
    @ProtoNumber(141) val sha: ByteArray = byteArrayOf(),
    @ProtoNumber(142) val httpsPort: Int = 0,
    @ProtoNumber(143) val httpsDomain: String = "",
    @ProtoNumber(150) val uploadDns: String = "",
)

/**
 * `cmd_0x346.ApplyUploadRspV3` inner response body (`f19`).
 *
 * Note that V3 uses different tag numbers than V2 for HTTPS and DNS fields:
 * `140 = httpsPort`, `150 = httpsDomain`, `160 = uploadDns`.
 */
@Serializable
internal class Cmd0x346ApplyUploadV3RespBody(
    @ProtoNumber(10) val retCode: Int = 0,
    @ProtoNumber(20) val retMsg: String = "",
    @ProtoNumber(30) val totalSpace: Long = 0L,
    @ProtoNumber(40) val usedSpace: Long = 0L,
    @ProtoNumber(50) val uploadedSize: Long = 0L,
    @ProtoNumber(60) val uploadIp: String = "",
    @ProtoNumber(70) val uploadDomain: String = "",
    @ProtoNumber(80) val uploadPort: Int = 0,
    @ProtoNumber(90) val uuid: ByteArray = byteArrayOf(),
    @ProtoNumber(100) val uploadKey: ByteArray = byteArrayOf(),
    @ProtoNumber(110) val boolFileExist: Long = 0L,
    @ProtoNumber(120) val packSize: Int = 0,
    @ProtoNumber(130) val uploadIpList: List<String> = emptyList(),
    @ProtoNumber(140) val httpsPort: Int = 0,
    @ProtoNumber(150) val httpsDomain: String = "",
    @ProtoNumber(160) val uploadDns: String = "",
)

@Serializable
internal class Cmd0x346ApplyUploadV2Resp(
    @ProtoNumber(1) val cmd: Int = 0,
    @ProtoNumber(2) val seq: Int = 0,
    @ProtoNumber(18) val applyUploadResp: Cmd0x346ApplyUploadV2RespBody = Cmd0x346ApplyUploadV2RespBody(),
)

@Serializable
internal class Cmd0x346ApplyUploadV3Resp(
    @ProtoNumber(1) val cmd: Int = 0,
    @ProtoNumber(2) val seq: Int = 0,
    @ProtoNumber(19) val applyUploadResp: Cmd0x346ApplyUploadV3RespBody = Cmd0x346ApplyUploadV3RespBody(),
)
