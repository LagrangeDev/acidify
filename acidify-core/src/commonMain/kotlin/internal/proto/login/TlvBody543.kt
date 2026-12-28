package org.ntqqrev.acidify.internal.proto.login

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.login.GatewayVerify$RspBody
@Serializable
internal class TlvBody543(
    @ProtoNumber(1) val seq: Long = 0L,
    @ProtoNumber(9) val commonInfo: RspCommonInfo = RspCommonInfo(),
    @ProtoNumber(60) val tipsInfo: RspTipsInfo = RspTipsInfo(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.login.GatewayVerify$RspCommonInfo
    @Serializable
    internal class RspCommonInfo(
        @ProtoNumber(10) val needVerifyScenes: UInt = 0u,
        @ProtoNumber(11) val rspNT: RspNT = RspNT(),
        @ProtoNumber(12) val a1Seq: UInt = 0u,
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.login.GatewayVerify$RspNT
        @Serializable
        internal class RspNT(
            @ProtoNumber(1) val uid: String = "",
            @ProtoNumber(2) val ua2: ByteArray = byteArrayOf(),
        )
    }

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.login.GatewayVerify$RspTipsInfo
    @Serializable
    internal class RspTipsInfo(
        @ProtoNumber(1) val sceneId: Int = 0,
        @ProtoNumber(2) val reviewProtectUrl: String = "",
        @ProtoNumber(5) val leftButton: Button? = null,
        @ProtoNumber(6) val rightButton: Button? = null,
        @ProtoNumber(7) val title: String = "",
        @ProtoNumber(8) val msg: String = "",
        @ProtoNumber(9) val buttons: List<Button> = emptyList(),
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.login.GatewayVerify$Button
        @Serializable
        internal class Button(
            @ProtoNumber(1) val title: String = "",
            @ProtoNumber(2) val action: Int = 0,
            @ProtoNumber(3) val url: String? = null,
        )
    }
}
