package org.ntqqrev.acidify.internal.proto.message

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.im_msg_body$RichText
@Serializable
internal class RichText(
    @ProtoNumber(1) val attr: Attr? = null,
    @ProtoNumber(2) val elems: List<Elem> = emptyList(),
    @ProtoNumber(3) val notOnlineFile: NotOnlineFile? = null,
    @ProtoNumber(4) val ptt: Ptt? = null,
    @ProtoNumber(5) val tmpPtt: TmpPtt? = null,
    @ProtoNumber(6) val trans211TmpMsg: Trans211TmpMsg? = null,
)
