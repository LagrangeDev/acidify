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
    @ProtoNumber(200) val flagSupportMediaPlatform: Int,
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
