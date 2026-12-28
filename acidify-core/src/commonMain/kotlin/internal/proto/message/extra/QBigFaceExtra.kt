package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.hummer.servtype.hummer_commelem$MsgElemInfo_servtype37
@Serializable
internal class QBigFaceExtra(
    @ProtoNumber(1) val aniStickerPackId: String = "",
    @ProtoNumber(2) val aniStickerId: String = "",
    @ProtoNumber(3) val faceId: Int = 0,
    @ProtoNumber(4) val sourceType: Int = 0,
    @ProtoNumber(5) val aniStickerType: Int = 0,
    @ProtoNumber(6) val resultId: String = "",
    @ProtoNumber(7) val preview: String = "",
    @ProtoNumber(8) val surpriseId: String? = null,
    @ProtoNumber(9) val randomType: Int = 0,
)
