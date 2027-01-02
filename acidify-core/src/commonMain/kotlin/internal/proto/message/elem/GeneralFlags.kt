package org.ntqqrev.acidify.internal.proto.message.elem

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.im_msg_body$GeneralFlags
@Serializable
internal class GeneralFlags(
    @ProtoNumber(1) val bubbleDiyTextId: Int = 0,
    @ProtoNumber(2) val groupFlagNew: Int = 0,
    @ProtoNumber(3) val uin: Long = 0L,
    @ProtoNumber(4) val rpId: ByteArray = byteArrayOf(),
    @ProtoNumber(5) val prpFold: Int = 0,
    @ProtoNumber(6) val longTextFlag: Int = 0,
    @ProtoNumber(7) val longTextResId: String = "",
    @ProtoNumber(8) val groupType: Int = 0,
    @ProtoNumber(9) val toUinFlag: Int = 0,
    @ProtoNumber(10) val glamourLevel: Int = 0,
    @ProtoNumber(11) val memberLevel: Int = 0,
    @ProtoNumber(12) val groupRankSeq: Long = 0L,
    @ProtoNumber(13) val olympicTorch: Int = 0,
    @ProtoNumber(14) val babyQGuideMsgCookie: ByteArray = byteArrayOf(),
    @ProtoNumber(15) val uin32ExpertFlag: Int = 0,
    @ProtoNumber(16) val bubbleSubId: Int = 0,
    @ProtoNumber(17) val pendantId: Long = 0L,
    @ProtoNumber(18) val rpIndex: ByteArray = byteArrayOf(),
    @ProtoNumber(19) val pbReserve: ResvAttr = ResvAttr(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.msg.hummer.resv.generalflags$ResvAttr
    @Serializable
    internal class ResvAttr(
        @ProtoNumber(5) val robotMsgFlag: Int = 0,
        @ProtoNumber(53) val pttWaveform: ByteArray = byteArrayOf(),
        @ProtoNumber(57) val autoReply: Int = 0,
        // Corresponds to PB bytes_hudong_mark
        @ProtoNumber(65) val levelInfo: LevelInfo? = null,
        @ProtoNumber(76) val deviceType: Int = 0,
        @ProtoNumber(88) val longmsgFlag: Long = 0L,
        @ProtoNumber(89) val botMetaData: BotMetaData? = null,
        @ProtoNumber(90) val ntExt: NtExt? = null,
    ) {
        @Serializable
        internal class LevelInfo(
            @ProtoNumber(1) val legacyLevel: Int = 0,
            @ProtoNumber(2) val level: Int = 0,
        )

        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.msg.hummer.resv.generalflags$BotMetaData
        @Serializable
        internal class BotMetaData(
            @ProtoNumber(1) val msgSrc: Int = 0,
            @ProtoNumber(2) val inlineBotAppid: Long = 0L,
            @ProtoNumber(3) val msgType: Int = 0,
            @ProtoNumber(4) val sourceGuild: Guild? = null,
            @ProtoNumber(5) val showMsgSetting: Boolean = false,
        ) {
            // Verified against Android QQ version 9.5.0.44475, 2026-12-28
            // Upstream PB: tencent.im.msg.hummer.resv.generalflags$Guild
            @Serializable
            internal class Guild(
                @ProtoNumber(1) val guildId: Long = 0L,
                @ProtoNumber(2) val guildName: String = "",
            )
        }

        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.msg.hummer.resv.generalflags$NTExt
        @Serializable
        internal class NtExt(
            @ProtoNumber(1) val c2cMsgSeq: Long = 0L,
        )
    }
}
