package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.hummer.resv.source_msg$ResvAttr
@Serializable
internal class SourceMsgResvAttr(
    @ProtoNumber(1) val oriMsgType: Int = 0,
    @ProtoNumber(2) val sourceMsgId: Long = 0L,
    @ProtoNumber(3) val senderUid: String = "",
)
