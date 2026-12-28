package org.ntqqrev.acidify.internal.proto.message

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.im_msg_body$TmpPtt
@Serializable
internal class TmpPtt(
    @ProtoNumber(1) val fileType: Int = 0,
    @ProtoNumber(2) val fileUuid: ByteArray = byteArrayOf(),
    @ProtoNumber(3) val fileMd5: ByteArray = byteArrayOf(),
    @ProtoNumber(4) val fileName: ByteArray = byteArrayOf(),
    @ProtoNumber(5) val fileSize: Long = 0L,
    @ProtoNumber(6) val pttTimes: Int = 0,
    @ProtoNumber(7) val userType: Int = 0,
    @ProtoNumber(8) val pttTransFlag: Int = 0,
    @ProtoNumber(9) val busiType: Int = 0,
    @ProtoNumber(10) val msgId: Long = 0L,
    @ProtoNumber(30) val pbReserve: ReserveStruct? = null,
    @ProtoNumber(31) val pttEncodeData: ByteArray = byteArrayOf(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.ptt_reserve.ptt_reserve$ReserveStruct
    @Serializable
    internal class ReserveStruct(
        @ProtoNumber(1) val changeVoice: Int = 0,
        @ProtoNumber(2) val generalFlags: ByteArray = byteArrayOf(),
        @ProtoNumber(3) val colorTextId: Int = 0,
        @ProtoNumber(5) val redpackType: Int = 0,
        @ProtoNumber(6) val redpackScoreId: ByteArray = byteArrayOf(),
        @ProtoNumber(7) val autoToTextVoice: Int = 0,
        @ProtoNumber(8) val voiceTextAbs: ByteArray = byteArrayOf(),
    )
}
