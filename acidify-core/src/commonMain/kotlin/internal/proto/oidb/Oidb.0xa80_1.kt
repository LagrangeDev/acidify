package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0xa80.oidb_cmd0xa80$ReqBody
@Serializable
internal class SetGroupMsgMaskReq(
    @ProtoNumber(1) val groups: List<ReqGroupInfo> = emptyList(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0xa80.oidb_cmd0xa80$ReqGroupInfo
    @Serializable
    internal class ReqGroupInfo(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val settings: List<MemberInfo> = emptyList(),
        @ProtoNumber(3) val op: Int = 0,
        @ProtoNumber(4) val clientType: Int = 0,
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.oidb.cmd0xa80.oidb_cmd0xa80$MemberInfo
        @Serializable
        internal class MemberInfo(
            @ProtoNumber(1) val uid: String = "",
            @ProtoNumber(4) val msgMask: Int = 0,
            @ProtoNumber(5) val groupMsgHideSwitch: Int? = null,
            @ProtoNumber(6) val groupMsgPreviewSwitch: Int? = null,
            @ProtoNumber(7) val groupRingtoneSwitch: Int? = null,
            @ProtoNumber(8) val groupVibrateSwitch: Int? = null,
            @ProtoNumber(9) val groupRingtoneId: Int? = null,
        )
    }
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0xa80.oidb_cmd0xa80$RspBody
@Serializable
internal class SetGroupMsgMaskResp(
    @ProtoNumber(1) val groups: List<RspGroupInfo> = emptyList(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0xa80.oidb_cmd0xa80$RspGroupInfo
    @Serializable
    internal class RspGroupInfo(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val result: Int = 0,
        @ProtoNumber(3) val message: String = "",
    )
}
