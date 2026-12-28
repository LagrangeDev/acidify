package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import org.ntqqrev.acidify.internal.proto.message.media.IPv4
import org.ntqqrev.acidify.internal.proto.misc.Cmd0x346DownloadInfo

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$ReqBody
@Serializable
internal class Oidb0xE37Req(
    @ProtoNumber(1) val subCommand: Int = 0,
    @ProtoNumber(2) val seq: Int = 0,
    @ProtoNumber(10) val uploadSuccBody: ByteArray? = null,
    @ProtoNumber(11) val deleteFileBody: ByteArray? = null,
    @ProtoNumber(14) val downloadBody: ApplyDownloadReq = ApplyDownloadReq(),
    @ProtoNumber(19) val uploadBody: ApplyUploadReqV3 = ApplyUploadReqV3(),
    @ProtoNumber(21) val applyUploadHitBody: ByteArray? = null,
    @ProtoNumber(101) val businessId: Int = 0,
    @ProtoNumber(102) val clientType: Int = 0,
    @ProtoNumber(200) val flagSupportMediaPlatform: Int = 0,
    @ProtoNumber(99999) val extensionReq: ExtensionReq? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$ApplyDownloadReq
    @Serializable
    internal class ApplyDownloadReq(
        @ProtoNumber(10) val selfUid: String = "",
        @ProtoNumber(20) val fileUuid: String = "",
        @ProtoNumber(30) val type: Int = 0,
        @ProtoNumber(50) val fileType: Int? = null,
        @ProtoNumber(60) val fileHash: String = "",
        @ProtoNumber(501) val needHttpsUrl: Int? = null,
        @ProtoNumber(600) val fileId: String? = null,
        @ProtoNumber(601) val t2: Int = 0,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$ApplyUploadReqV3
    @Serializable
    internal class ApplyUploadReqV3(
        @ProtoNumber(10) val senderUid: String = "",
        @ProtoNumber(20) val receiverUid: String = "",
        @ProtoNumber(30) val fileSize: Long = 0L,
        @ProtoNumber(40) val fileName: String = "",
        @ProtoNumber(50) val md510MCheckSum: ByteArray = byteArrayOf(),
        @ProtoNumber(60) val sha1CheckSum: ByteArray = byteArrayOf(),
        @ProtoNumber(70) val localPath: String = "",
        @ProtoNumber(80) val dangerLevel: Int? = null,
        @ProtoNumber(90) val totalSpace: Long? = null,
        @ProtoNumber(100) val contentType: Int? = null,
        @ProtoNumber(110) val md5CheckSum: ByteArray = byteArrayOf(),
        @ProtoNumber(120) val sha3CheckSum: ByteArray = byteArrayOf(),
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$ExtensionReq
    @Serializable
    internal class ExtensionReq(
        @ProtoNumber(1) val id: Long? = null,
        @ProtoNumber(2) val type: Long? = null,
        @ProtoNumber(3) val dstPhoneNum: String? = null,
        @ProtoNumber(4) val phoneConvertType: Int? = null,
        @ProtoNumber(20) val sig: ByteArray? = null,
        @ProtoNumber(100) val routeId: Long? = null,
        @ProtoNumber(90100) val delMessageReq: DelMessageReq? = null,
        @ProtoNumber(90200) val downloadUrlType: Int? = null,
        @ProtoNumber(90300) val pttFormat: Int? = null,
        @ProtoNumber(90400) val isNeedInnerIp: Int? = null,
        @ProtoNumber(90500) val netType: Int? = null,
        @ProtoNumber(90600) val voiceType: Int? = null,
        @ProtoNumber(90700) val fileType: Int? = null,
        @ProtoNumber(90800) val pttTime: Int? = null,
        @ProtoNumber(90900) val bdhCmdId: Int? = null,
        @ProtoNumber(91000) val reqTransferType: Int? = null,
        @ProtoNumber(91100) val isAuto: Int? = null,
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$DelMessageReq
        @Serializable
        internal class DelMessageReq(
            @ProtoNumber(1) val senderUin: Long? = null,
            @ProtoNumber(2) val receiverUin: Long? = null,
            @ProtoNumber(10) val msgTime: Long? = null,
            @ProtoNumber(20) val msgRandom: Int? = null,
            @ProtoNumber(30) val msgSeqNo: Int? = null,
        )
    }
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$RspBody
@Serializable
internal class Oidb0xE37Resp(
    @ProtoNumber(1) val subCommand: Int = 0,
    @ProtoNumber(2) val seq: Int = 0,
    @ProtoNumber(14) val downloadBody: ApplyDownloadRsp = ApplyDownloadRsp(),
    @ProtoNumber(19) val uploadBody: ApplyUploadRspV3 = ApplyUploadRspV3(),
    @ProtoNumber(50) val flagUseMediaPlatform: Int = 0,
    @ProtoNumber(101) val field101: Int = 0,
    @ProtoNumber(102) val field102: Int = 0,
    @ProtoNumber(200) val field200: Int = 0,
    @ProtoNumber(99999) val extensionRsp: ExtensionRsp? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$ApplyDownloadRsp
    @Serializable
    internal class ApplyDownloadRsp(
        @ProtoNumber(10) val retCode: Int = 0,
        @ProtoNumber(20) val retMsg: String = "",
        @ProtoNumber(30) val result: Cmd0x346DownloadInfo = Cmd0x346DownloadInfo(),
        @ProtoNumber(40) val fileInfo: ByteArray? = null,
        @ProtoNumber(50) val fileSha: ByteArray = byteArrayOf(),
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
        @ProtoNumber(90) val uuid: String = "",
        @ProtoNumber(100) val uploadKey: ByteArray = byteArrayOf(),
        @ProtoNumber(110) val boolFileExist: Boolean = false,
        @ProtoNumber(120) val packSize: Int = 0,
        @ProtoNumber(130) val uploadIpList: List<String> = emptyList(),
        @ProtoNumber(140) val uploadHttpsPort: Int = 0,
        @ProtoNumber(150) val uploadHttpsDomain: String = "",
        @ProtoNumber(160) val uploadDns: String = "",
        @ProtoNumber(170) val uploadLanip: String = "",
        @ProtoNumber(200) val fileIdCrc: String = "",
        @ProtoNumber(210) val rtpMediaPlatformUploadAddress: List<IPv4> = emptyList(),
        @ProtoNumber(220) val mediaPlatformUploadKey: ByteArray = byteArrayOf(),
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$ExtensionRsp
    @Serializable
    internal class ExtensionRsp(
        @ProtoNumber(1) val transferType: Int = 0,
        @ProtoNumber(2) val channelType: Int = 0,
        @ProtoNumber(3) val allowRetry: Int = 0,
        @ProtoNumber(4) val serverAddrIpv6List: AddrList? = null,
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.cs.cmd0x346.cmd0x346$AddrList
        @Serializable
        internal class AddrList(
            @ProtoNumber(2) val ipList: List<String> = emptyList(),
            @ProtoNumber(3) val domain: String = "",
            @ProtoNumber(4) val port: Int = 0,
        )
    }
}
