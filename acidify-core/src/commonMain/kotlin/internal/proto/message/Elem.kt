package org.ntqqrev.acidify.internal.proto.message

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import org.ntqqrev.acidify.internal.proto.message.elem.*

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.im_msg_body$Elem
@Serializable
internal class Elem(
    @ProtoNumber(1) val text: Text? = null,
    @ProtoNumber(2) val face: Face? = null,
    // Kept as raw ByteArray? so outgoing messages forward server compatQMsg verbatim without stripping unknown fields.
    @ProtoNumber(4) val notOnlineImage: ByteArray? = null,
    @ProtoNumber(5) val transElemInfo: TransElem? = null,
    @ProtoNumber(6) val marketFace: MarketFace? = null,
    // Kept as raw ByteArray? so outgoing messages forward server compatQMsg verbatim without stripping unknown fields.
    @ProtoNumber(8) val customFace: ByteArray? = null,
    @ProtoNumber(12) val richMsg: RichMsg? = null,
    @ProtoNumber(13) val groupFile: ByteArray? = null,
    @ProtoNumber(16) val extraInfo: ExtraInfo? = null,
    @ProtoNumber(19) val videoFile: VideoFile? = null,
    @ProtoNumber(24) val qqWalletMsg: ByteArray? = null,
    @ProtoNumber(32) val locationInfo: ByteArray? = null,
    @ProtoNumber(34) val smallEmoji: ByteArray? = null,
    @ProtoNumber(36) val arkApp: ByteArray? = null,
    @ProtoNumber(37) val generalFlags: GeneralFlags? = null,
    @ProtoNumber(45) val srcMsg: SourceMsg? = null,
    @ProtoNumber(49) val patElem: ByteArray? = null,
    @ProtoNumber(51) val lightAppElem: LightAppElem? = null,
    @ProtoNumber(53) val commonElem: CommonElem? = null,
)
