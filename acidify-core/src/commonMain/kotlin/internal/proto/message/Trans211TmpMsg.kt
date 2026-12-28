package org.ntqqrev.acidify.internal.proto.message

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.nt_im_msg_body$Trans211TmpMsg
@Serializable
internal class Trans211TmpMsg(
    @ProtoNumber(1) val msgBody: ByteArray = byteArrayOf(),
    @ProtoNumber(2) val c2CCmd: Int = 0,
)
