package org.ntqqrev.acidify.internal.proto.misc

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$ReqBody
@Serializable
internal class Cmd0x346Req(
    @ProtoNumber(1) val cmd: Int,
    @ProtoNumber(2) val seq: Int,
    @ProtoNumber(14) val applyDownloadReq: ApplyDownloadReq? = null,
    @ProtoNumber(18) val applyUploadV2Req: ApplyUploadReq? = null,
    @ProtoNumber(19) val applyUploadV3Req: ApplyUploadReq? = null,
    @ProtoNumber(101) val businessId: Int,
    @ProtoNumber(102) val clientType: Int,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$ApplyDownloadReq
    @Serializable
    internal class ApplyDownloadReq(
        @ProtoNumber(10) val uin: Long,
        @ProtoNumber(20) val uuid: ByteArray,
        @ProtoNumber(30) val ownerType: Int,
        @ProtoNumber(50) val fileType: Int? = null,
        @ProtoNumber(60) val fileIdCrc: String? = null,
        @ProtoNumber(500) val extUinType: Int? = null,
        @ProtoNumber(501) val needHttpsUrl: Int? = null,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$ApplyUploadReqV3
    @Serializable
    internal class ApplyUploadReq(
        @ProtoNumber(10) val senderUin: Long,
        @ProtoNumber(20) val recverUin: Long,
        @ProtoNumber(30) val fileSize: Long,
        @ProtoNumber(40) val fileName: String,
        @ProtoNumber(50) val md510MCheckSum: ByteArray,
        @ProtoNumber(60) val sha: ByteArray,
        @ProtoNumber(70) val localPath: String,
        @ProtoNumber(80) val dangerLevel: Int,
        @ProtoNumber(90) val totalSpace: Long,
        @ProtoNumber(110) val md5: ByteArray? = null,
        @ProtoNumber(120) val sha3: ByteArray? = null,
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$RspBody
@Serializable
internal class Cmd0x346Resp(
    @ProtoNumber(1) val cmd: Int = 0,
    @ProtoNumber(2) val seq: Int = 0,
    @ProtoNumber(14) val applyDownloadResp: ApplyDownloadRsp = ApplyDownloadRsp(),
    @ProtoNumber(18) val applyUploadV2Resp: ApplyUploadRspV2 = ApplyUploadRspV2(),
    @ProtoNumber(19) val applyUploadV3Resp: ApplyUploadRspV3 = ApplyUploadRspV3(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$ApplyDownloadRsp
    @Serializable
    internal class ApplyDownloadRsp(
        @ProtoNumber(10) val retCode: Int = 0,
        @ProtoNumber(20) val retMsg: String = "",
        @ProtoNumber(30) val downloadInfo: Cmd0x346DownloadInfo = Cmd0x346DownloadInfo(),
        @ProtoNumber(50) val fileSha: ByteArray = byteArrayOf(),
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$ApplyUploadRspV2
    @Serializable
    internal class ApplyUploadRspV2(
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
        // Stored as Long instead of Boolean because kotlinx.serialization.protobuf rejects varints other than 0/1.
        @ProtoNumber(110) val boolFileExist: Long = 0L,
        @ProtoNumber(120) val packSize: Int = 0,
        @ProtoNumber(130) val uploadIpList: List<String> = emptyList(),
        @ProtoNumber(140) val uploadMethod: Int = 0,
        @ProtoNumber(141) val sha: ByteArray = byteArrayOf(),
        @ProtoNumber(142) val httpsPort: Int = 0,
        @ProtoNumber(143) val httpsDomain: String = "",
        @ProtoNumber(150) val uploadDns: String = "",
        @ProtoNumber(160) val uploadLanIp: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$ApplyUploadRspV3
    @Serializable
    internal class ApplyUploadRspV3(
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
        // Stored as Long instead of Boolean because kotlinx.serialization.protobuf rejects varints other than 0/1.
        @ProtoNumber(110) val boolFileExist: Long = 0L,
        @ProtoNumber(120) val packSize: Int = 0,
        @ProtoNumber(130) val uploadIpList: List<String> = emptyList(),
        @ProtoNumber(140) val httpsPort: Int = 0,
        @ProtoNumber(150) val httpsDomain: String = "",
        @ProtoNumber(160) val uploadDns: String = "",
        @ProtoNumber(170) val uploadLanIp: String = "",
        @ProtoNumber(200) val fileIdCrc: String = "",
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$DownloadInfo
@Serializable
internal class Cmd0x346DownloadInfo(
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
    @ProtoNumber(120) val mediaPlatformDownloadKey: ByteArray = byteArrayOf(),
    @ProtoNumber(130) val downloadIpv6List: List<String> = emptyList(),
)
