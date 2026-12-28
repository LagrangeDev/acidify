package org.ntqqrev.acidify.internal.proto.login

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.login.GatewayVerify$ReqBody
@Serializable
internal class AndroidTlvBody542(
    @ProtoNumber(1) val seq: Long? = null,
    @ProtoNumber(9) val commonInfo: ReqCommonInfo? = null,
    @ProtoNumber(17) val field17: Int = 0,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.login.GatewayVerify$ReqCommonInfo
    @Serializable
    internal class ReqCommonInfo(
        @ProtoNumber(9) val reqNeedUidFlag: Boolean? = null,
        @ProtoNumber(10) val reqNeedVerifyScenes: Int? = null,
        @ProtoNumber(12) val supportDiffPasswdCanVerify: Boolean = false,
        @ProtoNumber(15) val passwdErrSupportIdentityVerify: Boolean = false,
        @ProtoNumber(17) val needRemindInCancelStatus: Boolean? = null,
    )
}
