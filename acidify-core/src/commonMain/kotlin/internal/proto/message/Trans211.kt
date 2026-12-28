package org.ntqqrev.acidify.internal.proto.message

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: msf.msgsvc.msg_svc$Trans0x211
@Serializable
internal class Trans211(
    @ProtoNumber(1) val toUin: Long = 0L,
    @ProtoNumber(2) val ccCmd: Int = 0,
    @ProtoNumber(3) val instCtrl: InstCtrl? = null,
    @ProtoNumber(4) val sig: ByteArray? = null,
    @ProtoNumber(5) val c2cType: Int? = null,
    @ProtoNumber(6) val serviceType: Int? = null,
    @ProtoNumber(7) val datalineFlag: Int? = null,
    @ProtoNumber(8) val uid: String = "",
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.msg.im_msg_head$InstCtrl
    @Serializable
    internal class InstCtrl(
        @ProtoNumber(1) val msgSendToInst: List<InstInfo> = emptyList(),
        @ProtoNumber(2) val msgExcludeInst: List<InstInfo> = emptyList(),
        @ProtoNumber(3) val fromInst: InstInfo? = null,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.msg.im_msg_head$InstInfo
    @Serializable
    internal class InstInfo(
        @ProtoNumber(1) val appId: Int,
        @ProtoNumber(2) val instId: Int,
        @ProtoNumber(3) val platform: Int,
        @ProtoNumber(10) val deviceType: Int? = null,
    )
}
