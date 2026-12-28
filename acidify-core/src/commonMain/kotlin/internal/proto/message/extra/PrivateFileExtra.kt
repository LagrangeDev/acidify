package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import org.ntqqrev.acidify.internal.proto.message.NotOnlineFile

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.s2c.msgtype0x211.submsgtype0x4.SubMsgType0x4$MsgBody
@Serializable
internal class PrivateFileExtra(
    @ProtoNumber(1) val notOnlineFile: NotOnlineFile = NotOnlineFile(),
    @ProtoNumber(2) val msgTime: Long = 0L,
    @ProtoNumber(4) val fileImageInfo: ByteArray? = null,
    @ProtoNumber(6) val multiForwardExtra: MultiForwardFileExtraWrapper? = null,
)
