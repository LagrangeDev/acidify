package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x857.TroopTips0x857$QQGroupDigestMsg
@Serializable
internal class GroupEssenceMessageChange(
    @ProtoNumber(1) val groupUin: Long = 0L,
    @ProtoNumber(2) val msgSequence: Int = 0,
    @ProtoNumber(3) val random: Int = 0,
    @ProtoNumber(4) val setFlag: Int = 0,
    @ProtoNumber(5) val memberUin: Long = 0L,
    @ProtoNumber(6) val operatorUin: Long = 0L,
    @ProtoNumber(7) val opTime: Long = 0L,
    @ProtoNumber(8) val latestMsgSequence: Int = 0,
    @ProtoNumber(9) val operatorNick: ByteArray = byteArrayOf(),
    @ProtoNumber(10) val senderNick: ByteArray = byteArrayOf(),
)
