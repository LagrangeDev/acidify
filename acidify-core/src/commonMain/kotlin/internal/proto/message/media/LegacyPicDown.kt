package org.ntqqrev.acidify.internal.proto.message.media

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x352.cmd0x352$ReqBody
@Serializable
internal class OffPicDownReqBody(
    @ProtoNumber(1) val subCmd: Int,
    @ProtoNumber(3) val getImgUrlReq: List<OffPicGetImgUrlReq>,
    @ProtoNumber(10) val netType: Int,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x352.cmd0x352$GetImgUrlReq
@Serializable
internal class OffPicGetImgUrlReq(
    @ProtoNumber(1) val srcUin: Long? = null,
    @ProtoNumber(2) val dstUin: Long,
    @ProtoNumber(3) val fileResId: ByteArray,
    @ProtoNumber(4) val urlFlag: Int,
    @ProtoNumber(6) val urlType: Int,
    @ProtoNumber(7) val reqTerm: Int,
    @ProtoNumber(8) val reqPlatformType: Int,
    @ProtoNumber(9) val srcFileType: Int,
    @ProtoNumber(11) val addressBook: Boolean,
    @ProtoNumber(12) val buType: Int,
    @ProtoNumber(13) val buildVer: ByteArray,
    @ProtoNumber(14) val picUpTimestamp: Long,
    @ProtoNumber(15) val reqTransferType: Int,
    @ProtoNumber(17) val srcUid: String = "",
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x352.cmd0x352$RspBody
@Serializable
internal class OffPicDownRspBody(
    @ProtoNumber(1) val subCmd: Int = 0,
    @ProtoNumber(3) val getImgUrlRsp: List<OffPicGetImgUrlRsp> = emptyList(),
    @ProtoNumber(4) val newBigchan: Boolean = false,
    @ProtoNumber(10) val failMsg: String = "",
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x352.cmd0x352$GetImgUrlRsp
@Serializable
internal class OffPicGetImgUrlRsp(
    @ProtoNumber(1) val fileResId: ByteArray = byteArrayOf(),
    @ProtoNumber(3) val result: Int = 0,
    @ProtoNumber(4) val failMsg: String = "",
    @ProtoNumber(5) val thumbDownUrl: List<String> = emptyList(),
    @ProtoNumber(6) val originalDownUrl: List<String> = emptyList(),
    @ProtoNumber(7) val imgInfo: OffPicImgInfo? = null,
    @ProtoNumber(10) val thumbDownPara: String = "",
    @ProtoNumber(11) val originalDownPara: String = "",
    @ProtoNumber(12) val downDomain: String = "",
    @ProtoNumber(13) val bigDownUrl: List<String> = emptyList(),
    @ProtoNumber(14) val bigDownPara: String = "",
    @ProtoNumber(15) val bigThumbDownPara: String = "",
    @ProtoNumber(16) val httpsUrlFlag: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x352.cmd0x352$ImgInfo
@Serializable
internal class OffPicImgInfo(
    @ProtoNumber(1) val fileMd5: ByteArray = byteArrayOf(),
    @ProtoNumber(2) val fileType: Int = 0,
    @ProtoNumber(3) val fileSize: Long = 0L,
    @ProtoNumber(4) val fileWidth: Int = 0,
    @ProtoNumber(5) val fileHeight: Int = 0,
    @ProtoNumber(6) val fileFlag: Long = 0L,
    @ProtoNumber(7) val fileCutPos: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x388.cmd0x388$ReqBody
@Serializable
internal class GroupPicDownReqBody(
    @ProtoNumber(1) val netType: Int,
    @ProtoNumber(2) val subCmd: Int,
    @ProtoNumber(4) val getImgUrlReq: List<GroupPicGetImgUrlReq>,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x388.cmd0x388$GetImgUrlReq
@Serializable
internal class GroupPicGetImgUrlReq(
    @ProtoNumber(1) val groupCode: Long,
    @ProtoNumber(2) val dstUin: Long,
    @ProtoNumber(3) val fileId: Long,
    @ProtoNumber(4) val fileMd5: ByteArray,
    @ProtoNumber(5) val urlFlag: Int,
    @ProtoNumber(6) val urlType: Int,
    @ProtoNumber(7) val reqTerm: Int,
    @ProtoNumber(8) val reqPlatformType: Int,
    @ProtoNumber(10) val buType: Int,
    @ProtoNumber(11) val buildVer: ByteArray,
    @ProtoNumber(12) val fileId64: Long,
    @ProtoNumber(13) val fileSize: Long? = null,
    @ProtoNumber(14) val originalPic: Int? = null,
    @ProtoNumber(15) val retryReq: Int? = null,
    @ProtoNumber(19) val picUpTimestamp: Long,
    @ProtoNumber(20) val reqTransferType: Int,
    @ProtoNumber(23) val downloadIndex: ByteArray? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x388.cmd0x388$RspBody
@Serializable
internal class GroupPicDownRspBody(
    @ProtoNumber(1) val clientIp: Int = 0,
    @ProtoNumber(2) val subCmd: Int = 0,
    @ProtoNumber(4) val getImgUrlRsp: List<GroupPicGetImgUrlRsp> = emptyList(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x388.cmd0x388$GetImgUrlRsp
@Serializable
internal class GroupPicGetImgUrlRsp(
    @ProtoNumber(2) val fileMd5: ByteArray = byteArrayOf(),
    @ProtoNumber(3) val result: Int = 0,
    @ProtoNumber(4) val failMsg: String = "",
    @ProtoNumber(5) val imgInfo: GroupPicImgInfo? = null,
    @ProtoNumber(6) val thumbDownUrl: List<String> = emptyList(),
    @ProtoNumber(7) val originalDownUrl: List<String> = emptyList(),
    @ProtoNumber(8) val bigDownUrl: List<String> = emptyList(),
    @ProtoNumber(11) val downDomain: String = "",
    @ProtoNumber(12) val thumbDownPara: String = "",
    @ProtoNumber(13) val originalDownPara: String = "",
    @ProtoNumber(14) val bigDownPara: String = "",
    @ProtoNumber(15) val fileId: Long = 0L,
    @ProtoNumber(20) val httpsUrlFlag: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x388.cmd0x388$ImgInfo
@Serializable
internal class GroupPicImgInfo(
    @ProtoNumber(1) val fileMd5: ByteArray = byteArrayOf(),
    @ProtoNumber(2) val fileType: Int = 0,
    @ProtoNumber(3) val fileSize: Long = 0L,
    @ProtoNumber(4) val fileWidth: Int = 0,
    @ProtoNumber(5) val fileHeight: Int = 0,
)
