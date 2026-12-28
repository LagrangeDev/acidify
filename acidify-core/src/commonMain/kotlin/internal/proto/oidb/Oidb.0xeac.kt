package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0xeac.oidb_0xeac$ReqBody
@Serializable
internal class SetGroupEssenceMessageReq(
    @ProtoNumber(1) val groupCode: Long = 0L,
    @ProtoNumber(2) val sequence: Long = 0L,
    @ProtoNumber(3) val random: Int = 0,
)
