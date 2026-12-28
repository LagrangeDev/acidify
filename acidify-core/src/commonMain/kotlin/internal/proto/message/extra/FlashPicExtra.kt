package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import org.ntqqrev.acidify.internal.proto.message.elem.CustomFace
import org.ntqqrev.acidify.internal.proto.message.elem.NotOnlineImage

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.hummer.servtype.hummer_commelem$MsgElemInfo_servtype3
@Serializable
internal class FlashPicExtra(
    @ProtoNumber(1) val flashTroopPic: CustomFace? = null,
    @ProtoNumber(2) val flashC2cPic: NotOnlineImage? = null,
)
