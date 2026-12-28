package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x89a.oidb_0x89a$ReqBody
@Serializable
internal class SetGroupWholeMuteReq(
    @ProtoNumber(1) val groupCode: Long = 0L,
    @ProtoNumber(2) val state: GroupInfo = GroupInfo(),
    @ProtoNumber(3) val originalOperatorUin: Long? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x89a.oidb_0x89a$groupinfo
    @Serializable
    internal class GroupInfo(
        @ProtoNumber(17) val isMute: Int = 0,
    )
}
