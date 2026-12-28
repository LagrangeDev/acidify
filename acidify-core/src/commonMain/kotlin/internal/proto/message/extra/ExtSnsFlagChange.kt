package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.s2c.msgtype0x210.submsgtype0x27.SubMsgType0x27$MsgBody
@Serializable
internal class ExtSnsFlagChange(
    @ProtoNumber(1) val bodies: List<ForwardBody> = emptyList(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x210.submsgtype0x27.SubMsgType0x27$ForwardBody
    @Serializable
    internal class ForwardBody(
        @ProtoNumber(1) val notifyType: Int = 0,
        @ProtoNumber(2) val type: Int = 0,
        @ProtoNumber(9) val modFriendRemark: ByteArray? = null,
        @ProtoNumber(12) val modGroupProfile: ByteArray? = null,
        @ProtoNumber(14) val delFriend: DelFriend? = null,
        @ProtoNumber(20) val configuration: ModSnsGeneralInfo? = null,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x210.submsgtype0x27.SubMsgType0x27$DelFriend
    @Serializable
    internal class DelFriend(
        @ProtoNumber(1) val uids: List<String> = emptyList(),
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x210.submsgtype0x27.SubMsgType0x27$ModSnsGeneralInfo
    @Serializable
    internal class ModSnsGeneralInfo(
        @ProtoNumber(1) val bodies: List<SnsUpdateBuffer> = emptyList(),
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.s2c.msgtype0x210.submsgtype0x27.SubMsgType0x27$SnsUpateBuffer
        @Serializable
        internal class SnsUpdateBuffer(
            @ProtoNumber(1) val uid: String = "",
            @ProtoNumber(2) val groupUin: Long? = null,
            @ProtoNumber(3) val result: Int = 0,
            @ProtoNumber(400) val infos: List<SnsUpdateItem> = emptyList(),
            @ProtoNumber(401) val idList: List<Int> = emptyList(),
        )
    }

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x210.submsgtype0x27.SubMsgType0x27$SnsUpdateItem
    @Serializable
    internal class SnsUpdateItem(
        @ProtoNumber(1) val extSnsFlagKey: Int = 0,
        @ProtoNumber(2) val value: ByteArray = byteArrayOf(),
    )
}
