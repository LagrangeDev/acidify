package org.ntqqrev.acidify.internal.proto.message.elem

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.nt_im_msg_body$LightAppElem
@Serializable
internal class LightAppElem(
    @ProtoNumber(1) val bytesData: ByteArray = byteArrayOf(),
    @ProtoNumber(2) val bytesMsgResid: ByteArray = byteArrayOf(),
)
