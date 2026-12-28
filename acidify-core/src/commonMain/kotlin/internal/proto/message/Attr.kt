package org.ntqqrev.acidify.internal.proto.message

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoIntegerType
import kotlinx.serialization.protobuf.ProtoNumber
import kotlinx.serialization.protobuf.ProtoType

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.nt_im_msg_body$Attr
@Serializable
internal class Attr(
    @ProtoNumber(1) @ProtoType(ProtoIntegerType.SIGNED) val codePage: Int = 0,
    @ProtoNumber(2) val time: Long = 0L,
    @ProtoNumber(3) val random: Int = 0,
    @ProtoNumber(4) val color: Int = 0,
    @ProtoNumber(5) val size: Int = 0,
    @ProtoNumber(6) val effect: Int = 0,
    @ProtoNumber(7) val charSet: Int = 0,
    @ProtoNumber(8) val pitchAndFamily: Int = 0,
    @ProtoNumber(9) val fontName: String = "",
    @ProtoNumber(10) val reserveData: ByteArray = byteArrayOf(),
)
