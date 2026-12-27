package org.ntqqrev.acidify.internal.proto.message.media

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

/**
 * `LongConn.OffPicDown` (`cmd_0x352`) request/response models matching NTQQ `C2CPicDownUrlFetchOp`.
 * Request classes omit zero defaults so `encodeDefaults = false` preserves all proto2 fields.
 */
@Serializable
internal class OffPicDownReqBody(
    @ProtoNumber(1) val subCmd: Int,
    @ProtoNumber(3) val getImgUrlReq: List<OffPicGetImgUrlReq>,
    @ProtoNumber(10) val netType: Int,
)

@Serializable
internal class OffPicGetImgUrlReq(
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
    @ProtoNumber(14) val picUpTimestamp: Int,
    @ProtoNumber(15) val reqTransferType: Int,
    @ProtoNumber(17) val srcUid: String = "",
)

@Serializable
internal class OffPicDownRspBody(
    @ProtoNumber(1) val subCmd: Int = 0,
    @ProtoNumber(3) val getImgUrlRsp: List<OffPicGetImgUrlRsp> = emptyList(),
)

@Serializable
internal class OffPicGetImgUrlRsp(
    @ProtoNumber(3) val result: Int = 0,
    @ProtoNumber(4) val failMsg: String = "",
    @ProtoNumber(10) val thumbDownPara: String = "",
    @ProtoNumber(11) val originalDownPara: String = "",
    @ProtoNumber(12) val downDomain: String = "",
    @ProtoNumber(14) val bigDownPara: String = "",
    @ProtoNumber(16) val httpsUrlFlag: Int = 0,
)

/**
 * `ImgStore.GroupPicDown` (`cmd_0x388`) request/response models matching NTQQ `GroupPicDownUrlFetchOp`.
 * Request classes omit zero defaults so `encodeDefaults = false` preserves all proto2 fields.
 */
@Serializable
internal class GroupPicDownReqBody(
    @ProtoNumber(1) val netType: Int,
    @ProtoNumber(2) val subCmd: Int,
    @ProtoNumber(4) val getImgUrlReq: List<GroupPicGetImgUrlReq>,
)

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
    @ProtoNumber(19) val picUpTimestamp: Int,
    @ProtoNumber(20) val reqTransferType: Int,
)

@Serializable
internal class GroupPicDownRspBody(
    @ProtoNumber(2) val subCmd: Int = 0,
    @ProtoNumber(4) val getImgUrlRsp: List<GroupPicGetImgUrlRsp> = emptyList(),
)

@Serializable
internal class GroupPicGetImgUrlRsp(
    @ProtoNumber(3) val result: Int = 0,
    @ProtoNumber(4) val failMsg: String = "",
    @ProtoNumber(11) val downDomain: String = "",
    @ProtoNumber(12) val thumbDownPara: String = "",
    @ProtoNumber(13) val originalDownPara: String = "",
    @ProtoNumber(14) val bigDownPara: String = "",
    @ProtoNumber(20) val httpsUrlFlag: Int = 0,
)
