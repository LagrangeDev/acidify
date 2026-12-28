package org.ntqqrev.acidify.internal.proto.message.elem

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.nt_im_msg_body$TransElem
@Serializable
internal class TransElem(
    @ProtoNumber(1) val elemType: Int = 0,
    @ProtoNumber(2) val elemValue: ByteArray = byteArrayOf(),
)
