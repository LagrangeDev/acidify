package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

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

@Serializable
internal class ClickInlineKeyboardButtonResp(
    @ProtoNumber(1) val status: Int = 0,
    @ProtoNumber(2) val promptText: String = "",
    @ProtoNumber(3) val promptType: Int = 0,
    @ProtoNumber(4) val promptIcon: Int = 0,
)
