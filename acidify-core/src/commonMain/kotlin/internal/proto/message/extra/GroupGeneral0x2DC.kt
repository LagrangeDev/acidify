package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import kotlinx.io.readUInt
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.writeBytes

internal class GroupGeneral0x2DC {
    internal val groupUin: Long
    internal val body: NotifyMsgBody

    internal constructor(byteArray: ByteArray) {
        val buffer = Buffer()
        buffer.writeBytes(byteArray)
        this.groupUin = buffer.readUInt().toLong()
        buffer.skip(3)
        body = buffer.readByteArray().pbDecode()
    }

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x857.TroopTips0x857$NotifyMsgBody
    @Serializable
    internal class NotifyMsgBody(
        @ProtoNumber(1) val type: Int = 0,
        @ProtoNumber(2) val msgTime: Long = 0L,
        @ProtoNumber(3) val msgExpires: Long = 0L,
        @ProtoNumber(4) val groupUin: Long = 0L,
        @ProtoNumber(5) val eventParam: ByteArray? = null,
        @ProtoNumber(11) val recall: GroupRecall? = null,
        @ProtoNumber(13) val serviceType: Int? = null,
        @ProtoNumber(21) val operatorUid: String? = null,
        @ProtoNumber(26) val generalGrayTip: GeneralGrayTip? = null,
        @ProtoNumber(33) val essenceMessageChange: GroupEssenceMessageChange? = null,
        @ProtoNumber(37) val msgSequence: Long = 0L,
        @ProtoNumber(39) val sysdbMsgId: Long = 0L,
        @ProtoNumber(44) val reaction: GroupReaction? = null,
    )
}
