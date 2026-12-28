package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.hummer.servtype.hummer_commelem$MsgElemInfo_servtype45
@Serializable
internal class MarkdownExtra(
    @ProtoNumber(1) val content: String = "",
    @ProtoNumber(5) val summary: String? = null,
    @ProtoNumber(6) val mdExtType: Int = 0,
)
