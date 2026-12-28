package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x112e.oidb_0x112e$ClickButtonRequest
@Serializable
internal class ClickInlineKeyboardButtonReq(
    @ProtoNumber(1) val guildId: Long? = null,
    @ProtoNumber(2) val channelId: Long? = null,
    @ProtoNumber(3) val botAppId: Long = 0L,
    @ProtoNumber(4) val msgSeq: Long = 0L,
    @ProtoNumber(5) val buttonId: String = "",
    @ProtoNumber(6) val callbackData: String = "",
    @ProtoNumber(7) val isPrivateChannel: Int = 0,
    @ProtoNumber(8) val groupId: Long? = null,
    @ProtoNumber(9) val chatType: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x112e.oidb_0x112e$ClickButtonReply
@Serializable
internal class ClickInlineKeyboardButtonResp(
    @ProtoNumber(1) val status: Int = 0,
    @ProtoNumber(2) val promptText: String = "",
    @ProtoNumber(3) val promptType: Int = 0,
    @ProtoNumber(4) val promptIcon: Int = 0,
)
