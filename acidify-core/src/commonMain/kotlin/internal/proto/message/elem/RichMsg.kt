package org.ntqqrev.acidify.internal.proto.message.elem

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.nt_im_msg_body$RichMsg
@Serializable
internal class RichMsg(
    @ProtoNumber(1) val bytesTemplate1: ByteArray = byteArrayOf(),
    @ProtoNumber(2) val serviceId: Int = 0,
    @ProtoNumber(3) val bytesMsgResid: ByteArray = byteArrayOf(),
    @ProtoNumber(4) val rand: Int = 0,
    @ProtoNumber(5) val seq: Int = 0,
    @ProtoNumber(6) val flags: Int = 0,
)
