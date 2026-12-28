package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x6d6.oidb_0x6d6$ReqBody
@Serializable
internal class Oidb0x6D6Req(
    @ProtoNumber(1) val uploadFile: UploadFileReqBody = UploadFileReqBody(),
    @ProtoNumber(2) val resendFile: ResendReqBody? = null,
    @ProtoNumber(3) val downloadFile: DownloadFileReqBody = DownloadFileReqBody(),
    @ProtoNumber(4) val deleteFile: DeleteFileReqBody = DeleteFileReqBody(),
    @ProtoNumber(5) val renameFile: RenameFileReqBody = RenameFileReqBody(),
    @ProtoNumber(6) val moveFile: MoveFileReqBody = MoveFileReqBody(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d6.oidb_0x6d6$UploadFileReqBody
    @Serializable
    internal class UploadFileReqBody(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val appId: Int = 0,
        @ProtoNumber(3) val busId: Int = 0,
        @ProtoNumber(4) val entrance: Int = 0,
        @ProtoNumber(5) val parentFolderId: String = "",
        @ProtoNumber(6) val fileName: String = "",
        @ProtoNumber(7) val localPath: String = "",
        @ProtoNumber(8) val fileSize: Long = 0L,
        @ProtoNumber(9) val sha: ByteArray = byteArrayOf(),
        @ProtoNumber(10) val sha3: ByteArray = byteArrayOf(),
        @ProtoNumber(11) val md5: ByteArray = byteArrayOf(),
        @ProtoNumber(15) val supportMultiUpload: Boolean = false,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d6.oidb_0x6d6$ResendReqBody
    @Serializable
    internal class ResendReqBody(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val appId: Int = 0,
        @ProtoNumber(3) val busId: Int = 0,
        @ProtoNumber(4) val fileId: String = "",
        @ProtoNumber(5) val sha: ByteArray = byteArrayOf(),
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d6.oidb_0x6d6$DownloadFileReqBody
    @Serializable
    internal class DownloadFileReqBody(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val appId: Int = 0,
        @ProtoNumber(3) val busId: Int = 0,
        @ProtoNumber(4) val fileId: String = "",
        @ProtoNumber(5) val thumbnailReq: Boolean? = null,
        @ProtoNumber(6) val urlType: Int? = null,
        @ProtoNumber(7) val previewReq: Boolean? = null,
        @ProtoNumber(8) val src: Int? = null,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d6.oidb_0x6d6$DeleteFileReqBody
    @Serializable
    internal class DeleteFileReqBody(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val appId: Int = 0,
        @ProtoNumber(3) val busId: Int = 0,
        @ProtoNumber(4) val parentFolderId: String = "",
        @ProtoNumber(5) val fileId: String = "",
        @ProtoNumber(6) val msgDbSeq: Int? = null,
        @ProtoNumber(7) val msgRand: Int? = null,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d6.oidb_0x6d6$RenameFileReqBody
    @Serializable
    internal class RenameFileReqBody(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val appId: Int = 0,
        @ProtoNumber(3) val busId: Int = 0,
        @ProtoNumber(4) val fileId: String = "",
        @ProtoNumber(5) val parentFolderId: String = "",
        @ProtoNumber(6) val newFileName: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d6.oidb_0x6d6$MoveFileReqBody
    @Serializable
    internal class MoveFileReqBody(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val appId: Int = 0,
        @ProtoNumber(3) val busId: Int = 0,
        @ProtoNumber(4) val fileId: String = "",
        @ProtoNumber(5) val parentFolderId: String = "",
        @ProtoNumber(6) val destFolderId: String = "",
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x6d6.oidb_0x6d6$RspBody
@Serializable
internal class Oidb0x6D6Resp(
    @ProtoNumber(1) val uploadFile: UploadFileRspBody = UploadFileRspBody(),
    @ProtoNumber(2) val resendFile: ResendRspBody? = null,
    @ProtoNumber(3) val downloadFile: DownloadFileRspBody = DownloadFileRspBody(),
    @ProtoNumber(4) val deleteFile: SimpleResp = SimpleResp(),
    @ProtoNumber(5) val renameFile: SimpleResp = SimpleResp(),
    @ProtoNumber(6) val moveFile: MoveFileRspBody = MoveFileRspBody(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d6.oidb_0x6d6$UploadFileRspBody
    @Serializable
    internal class UploadFileRspBody(
        @ProtoNumber(1) val retCode: Int = 0,
        @ProtoNumber(2) val retMsg: String = "",
        @ProtoNumber(3) val clientWording: String = "",
        @ProtoNumber(4) val uploadIp: String = "",
        @ProtoNumber(5) val serverDns: String = "",
        @ProtoNumber(6) val busId: Int = 0,
        @ProtoNumber(7) val fileId: String = "",
        @ProtoNumber(8) val fileKey: ByteArray = byteArrayOf(),
        @ProtoNumber(9) val checkKey: ByteArray = byteArrayOf(),
        @ProtoNumber(10) val fileExist: Boolean = false,
        @ProtoNumber(12) val uploadIpLanV4: List<String> = emptyList(),
        @ProtoNumber(13) val uploadIpLanV6: List<String> = emptyList(),
        @ProtoNumber(14) val uploadPort: Int = 0,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d6.oidb_0x6d6$ResendRspBody
    @Serializable
    internal class ResendRspBody(
        @ProtoNumber(1) val retCode: Int = 0,
        @ProtoNumber(2) val retMsg: String = "",
        @ProtoNumber(3) val clientWording: String = "",
        @ProtoNumber(4) val uploadIp: String = "",
        @ProtoNumber(5) val fileKey: ByteArray = byteArrayOf(),
        @ProtoNumber(6) val checkKey: ByteArray = byteArrayOf(),
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d6.oidb_0x6d6$DownloadFileRspBody
    @Serializable
    internal class DownloadFileRspBody(
        @ProtoNumber(1) val retCode: Int = 0,
        @ProtoNumber(2) val retMsg: String = "",
        @ProtoNumber(4) val downloadIp: String = "",
        @ProtoNumber(5) val downloadDns: String = "",
        @ProtoNumber(6) val downloadUrl: ByteArray = byteArrayOf(),
        @ProtoNumber(10) val cookieVal: ByteArray = byteArrayOf(),
        @ProtoNumber(11) val saveFileName: String = "",
        @ProtoNumber(13) val downloadDnsHttps: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d6.oidb_0x6d6$RenameFileRspBody
    @Serializable
    internal class SimpleResp(
        @ProtoNumber(1) val retCode: Int = 0,
        @ProtoNumber(2) val retMsg: String = "",
        @ProtoNumber(3) val clientWording: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d6.oidb_0x6d6$MoveFileRspBody
    @Serializable
    internal class MoveFileRspBody(
        @ProtoNumber(1) val retCode: Int = 0,
        @ProtoNumber(2) val retMsg: String = "",
        @ProtoNumber(3) val clientWording: String = "",
        @ProtoNumber(4) val parentFolderId: String = "",
    )
}
