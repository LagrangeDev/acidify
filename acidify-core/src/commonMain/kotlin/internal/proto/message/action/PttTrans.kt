package org.ntqqrev.acidify.internal.proto.message.action

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x355.Stt$ReqBody
@Serializable
internal class PttTransReq(
    @ProtoNumber(1) val type: Int,
    @ProtoNumber(2) val group: TransGroupPttReq? = null,
    @ProtoNumber(3) val c2c: TransC2CPttReq? = null,
    @ProtoNumber(5) val isNtv2: Int,
    @ProtoNumber(6) val storeId: Int,
    @ProtoNumber(10) val pttVersion: Int,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x355.Stt$TransGroupPttReq
    @Serializable
    class TransGroupPttReq(
        @ProtoNumber(1) val sessionId: Long,
        @ProtoNumber(2) val senderUin: Long,
        @ProtoNumber(3) val groupUin: Long,
        @ProtoNumber(4) val fileId: Int,
        @ProtoNumber(5) val md5: String,
        @ProtoNumber(6) val duration: Int,
        @ProtoNumber(7) val size: Long,
        @ProtoNumber(8) val format: Int,
        @ProtoNumber(9) val uuid: String,
        @ProtoNumber(10) val eventType: Int,
        @ProtoNumber(11) val pttBizType: Int? = null,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x355.Stt$TransC2CPttReq
    @Serializable
    class TransC2CPttReq(
        @ProtoNumber(1) val sessionId: Long,
        @ProtoNumber(2) val senderUin: Long,
        @ProtoNumber(3) val receiverUin: Long,
        @ProtoNumber(4) val uuid: String,
        @ProtoNumber(5) val duration: Int,
        @ProtoNumber(6) val size: Long,
        @ProtoNumber(7) val format: Int,
        @ProtoNumber(8) val eventType: Int,
        @ProtoNumber(9) val md5: String,
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.cs.cmd0x355.Stt$RspBody
@Serializable
internal class PttTransResp(
    @ProtoNumber(1) val subCmd: Int = 0,
    @ProtoNumber(2) val group: TransGroupPttResp? = null,
    @ProtoNumber(3) val c2c: TransC2CPttResp? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x355.Stt$TransGroupPttResp
    @Serializable
    class TransGroupPttResp(
        @ProtoNumber(1) val sessionId: Long = 0L,
        @ProtoNumber(2) val errorCode: Int = 0,
        @ProtoNumber(3) val waitTime: Int = 0,
        @ProtoNumber(9) val text: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.cs.cmd0x355.Stt$TransC2CPttResp
    @Serializable
    class TransC2CPttResp(
        @ProtoNumber(1) val sessionId: Long = 0L,
        @ProtoNumber(2) val errorCode: Int = 0,
        @ProtoNumber(3) val waitTime: Int = 0,
        @ProtoNumber(8) val text: String = "",
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.s2c.msgtype0x210.submsgtype0x3d.SttResultPush$MsgBody
@Serializable
internal class PttTransPush(
    @ProtoNumber(1) val subCmd: Int = 0,
    @ProtoNumber(2) val item: TransPttResp? = null,
    @ProtoNumber(3) val streamItem: TransPttShardRsp? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x210.submsgtype0x3d.SttResultPush$TransPttResp
    @Serializable
    class TransPttResp(
        @ProtoNumber(1) val sessionId: Long = 0L,
        @ProtoNumber(2) val pttType: Int = 0,
        @ProtoNumber(3) val errorCode: Int = 0,
        @ProtoNumber(4) val total: Int = 0,
        @ProtoNumber(5) val seq: Int = 0,
        @ProtoNumber(6) val pos: Int = 0,
        @ProtoNumber(7) val len: Int = 0,
        @ProtoNumber(8) val text: String = "",
        @ProtoNumber(9) val senderUin: Long = 0L,
        @ProtoNumber(10) val receiverUin: Long = 0L,
        @ProtoNumber(11) val fileId: Int = 0,
        @ProtoNumber(12) val md5: String = "",
        @ProtoNumber(13) val uuid: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x210.submsgtype0x3d.SttResultPush$TransPttShardRsp
    @Serializable
    class TransPttShardRsp(
        @ProtoNumber(1) val sessionId: Long = 0L,
        @ProtoNumber(2) val pttType: Int = 0,
        @ProtoNumber(3) val errorCode: Int = 0,
        @ProtoNumber(9) val senderUin: Long = 0L,
        @ProtoNumber(10) val receiverUin: Long = 0L,
        @ProtoNumber(12) val md5: String = "",
        @ProtoNumber(13) val uuid: String = "",
        @ProtoNumber(21) val curIdx: Int = 0,
        @ProtoNumber(22) val isTotalEnd: Boolean = false,
        @ProtoNumber(23) val isCurEnd: Boolean = false,
        @ProtoNumber(30) val incremental: TextRsp? = null,
        @ProtoNumber(31) val fixed: TextRsp? = null,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x210.submsgtype0x3d.SttResultPush$textRsp
    @Serializable
    class TextRsp(
        @ProtoNumber(4) val total: Int = 0,
        @ProtoNumber(5) val seq: Int = 0,
        @ProtoNumber(6) val pos: Int = 0,
        @ProtoNumber(7) val len: Int = 0,
        @ProtoNumber(8) val text: String = "",
    )
}
