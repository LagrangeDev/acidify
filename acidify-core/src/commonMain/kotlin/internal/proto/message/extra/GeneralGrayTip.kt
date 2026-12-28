package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x857.TroopTips0x857$GeneralGrayTipInfo
@Serializable
internal class GeneralGrayTip(
    @ProtoNumber(1) val bizType: Int = 0,
    @ProtoNumber(2) val busiId: Long = 0L,
    @ProtoNumber(6) val templId: Long = 0L,
    @ProtoNumber(7) val templateParams: Map<String, String> = emptyMap(),
    @ProtoNumber(8) val content: ByteArray = byteArrayOf(),
    @ProtoNumber(10) val tipsSeqId: Long = 0L,
)
