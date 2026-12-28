package org.ntqqrev.acidify.internal.proto.message

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.im_msg_body$MsgBody
@Serializable
internal class MessageBody(
    @ProtoNumber(1) val richText: RichText = RichText(),
    @ProtoNumber(2) val msgContent: ByteArray = byteArrayOf(),
    @ProtoNumber(3) val msgEncryptContent: ByteArray = byteArrayOf(),
)
