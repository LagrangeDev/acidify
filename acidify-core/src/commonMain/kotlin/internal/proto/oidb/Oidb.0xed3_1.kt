package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0xed3.oidb_cmd0xed3$ReqBody
@Serializable
internal class PokeReq(
    @ProtoNumber(1) val targetUin: Long = 0L,
    @ProtoNumber(2) val groupUin: Long = 0L,
    @ProtoNumber(3) val msgSeq: Long? = null,
    @ProtoNumber(4) val msgRand: Int? = null,
    @ProtoNumber(5) val friendUin: Long = 0L,
    @ProtoNumber(6) val nudgeType: Int = 0,
)
