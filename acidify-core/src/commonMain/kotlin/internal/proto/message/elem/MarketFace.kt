package org.ntqqrev.acidify.internal.proto.message.elem

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.nt_im_msg_body$MarketFace
@Serializable
internal class MarketFace(
    @ProtoNumber(1) val summary: String = "",
    @ProtoNumber(2) val itemType: Int = 0,
    @ProtoNumber(3) val info: Int = 0,
    @ProtoNumber(4) val faceId: ByteArray = byteArrayOf(),
    @ProtoNumber(5) val tabId: Int = 0,
    @ProtoNumber(6) val subType: Int = 0,
    @ProtoNumber(7) val key: String = "",
    @ProtoNumber(9) val mediaType: Int = 0,
    @ProtoNumber(10) val width: Int = 0,
    @ProtoNumber(11) val height: Int = 0,
    @ProtoNumber(13) val pbReserve: ResvAttr = ResvAttr(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: com.tencent.im.msg.hummer.resv12.MarketFaceExtPb$ResvAttr
    @Serializable
    internal class ResvAttr(
        @ProtoNumber(1) val supportSize: List<SupportSize> = emptyList(),
        @ProtoNumber(2) val sourceType: Int = 0,
        @ProtoNumber(8) val emojiType: Int = 0,
        @ProtoNumber(9) val apngSupportSize: List<SupportSize> = emptyList(),
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: com.tencent.im.msg.hummer.resv12.MarketFaceExtPb$SupportSize
        @Serializable
        internal class SupportSize(
            @ProtoNumber(1) val width: Int = 0,
            @ProtoNumber(2) val height: Int = 0,
        )
    }
}
