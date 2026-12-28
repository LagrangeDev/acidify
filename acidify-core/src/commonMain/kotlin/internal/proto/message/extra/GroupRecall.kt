package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x857.TroopTips0x857$MessageRecallReminder
@Serializable
internal class GroupRecall(
    @ProtoNumber(1) val operatorUid: String = "",
    @ProtoNumber(3) val recallMessages: List<MessageMeta> = emptyList(),
    @ProtoNumber(4) val reminderContent: String = "",
    @ProtoNumber(5) val userDef: ByteArray? = null,
    @ProtoNumber(6) val groupType: Int = 0,
    @ProtoNumber(7) val opType: Int = 0,
    @ProtoNumber(8) val adminUin: Long = 0L,
    @ProtoNumber(9) val tipInfo: WithDrawWordingInfo? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x857.TroopTips0x857$MessageRecallReminder$MessageMeta
    @Serializable
    internal class MessageMeta(
        @ProtoNumber(1) val sequence: Int = 0,
        @ProtoNumber(2) val time: Long = 0L,
        @ProtoNumber(3) val random: Int = 0,
        @ProtoNumber(4) val type: Int = 0,
        @ProtoNumber(5) val flag: Int = 0,
        @ProtoNumber(6) val authorUid: String = "",
        @ProtoNumber(7) val isAnonyMsg: Int = 0,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x857.TroopTips0x857$MessageRecallReminder$WithDrawWordingInfo
    @Serializable
    internal class WithDrawWordingInfo(
        @ProtoNumber(1) val itemId: Int = 0,
        @ProtoNumber(2) val tip: String? = null,
    )
}
