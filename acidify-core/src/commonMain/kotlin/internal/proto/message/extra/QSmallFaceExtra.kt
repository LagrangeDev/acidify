package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.hummer.servtype.hummer_commelem$MsgElemInfo_servtype33
@Serializable
internal class QSmallFaceExtra(
    @ProtoNumber(1) val faceId: Int = 0,
    @ProtoNumber(2) val text: String = "",
    @ProtoNumber(3) val compatText: String = "",
)
