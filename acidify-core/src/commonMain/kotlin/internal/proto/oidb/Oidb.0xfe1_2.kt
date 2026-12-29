package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.profilecard.pb.oidb_0xfe1$ReqBody
@Serializable
internal class FetchUserInfoByUinReq(
    @ProtoNumber(1) val uin: List<Long> = emptyList(),
    @ProtoNumber(2) val incrementGetStartTime: Long? = null,
    @ProtoNumber(3) val reqParam: ReqData? = null,
    @ProtoNumber(5) val token: ByteArray? = null,
    @ProtoNumber(7) val reqAppid: Int? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.profilecard.pb.oidb_0xfe1$ReqBody
@Serializable
internal class FetchUserInfoByUidReq(
    @ProtoNumber(1) val uid: String = "",
    @ProtoNumber(2) val incrementGetStartTime: Long? = null,
    @ProtoNumber(3) val reqParam: ReqData? = null,
    @ProtoNumber(5) val token: ByteArray? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.profilecard.pb.oidb_0xfe1$ReqData
@Serializable
internal class ReqData(
    @ProtoNumber(1) val basicFieldIds: List<Int> = emptyList(),
    @ProtoNumber(3) val reqSrc: Int? = null,
    @ProtoNumber(4) val maxPackageSize: Int? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.profilecard.pb.oidb_0xfe1$RspBody
@Serializable
internal class FetchUserInfoResp(
    @ProtoNumber(1) val body: List<UserData> = emptyList(),
    // Field 2 is intentionally omitted: UIN mode returns repeated uint64 (unfinishedUins), while UID mode returns repeated string.
    @ProtoNumber(4) val fieldIdErrMsg: Map<Int, ByteArray> = emptyMap(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: com.tencent.mobileqq.profilecard.pb.oidb_0xfe1$UserData
    @Serializable
    internal class UserData(
        // Field 1 is intentionally omitted: UIN mode returns uint64 (fuin), while UID mode (0xfe1_2) returns string (uid).
        @ProtoNumber(2) val properties: UserDataInfo = UserDataInfo(),
        @ProtoNumber(3) val uin: Long = 0L,
        @ProtoNumber(5) val userState: Long = 0L,
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: com.tencent.mobileqq.profilecard.pb.oidb_0xfe1$UserDataInfo
        @Serializable
        internal class UserDataInfo(
            @ProtoNumber(1) val numberProps: Map<Int, Long> = emptyMap(),
            @ProtoNumber(2) val bytesProps: Map<Int, ByteArray> = emptyMap(),
        )
    }
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.oidb.oidb_headinfo$RspHeadInfo
@Serializable
internal class UserAvatarInfo(
    @ProtoNumber(1) val status: Int = 0,
    @ProtoNumber(2) val faceType: Int = 0,
    @ProtoNumber(3) val lastUpdateTimestamp: Long = 0L,
    @ProtoNumber(4) val faceFlag: Int = 0,
    @ProtoNumber(5) val url: String = "",
    @ProtoNumber(6) val sysId: Int = 0,
    @ProtoNumber(7) val dstUid: String = "",
    @ProtoNumber(8) val headVerify: String = "",
)
