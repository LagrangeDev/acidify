package org.ntqqrev.acidify.internal.proto.message.elem

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.im_msg_body$NotOnlineImage
@Serializable
internal class NotOnlineImage(
    @ProtoNumber(1) val filePath: ByteArray = byteArrayOf(),
    @ProtoNumber(2) val fileLen: Int = 0,
    @ProtoNumber(3) val downloadPath: ByteArray = byteArrayOf(),
    @ProtoNumber(4) val oldVerSendFile: ByteArray = byteArrayOf(),
    @ProtoNumber(5) val imgType: Int = 0,
    @ProtoNumber(6) val previewsImage: ByteArray = byteArrayOf(),
    @ProtoNumber(7) val picMd5: ByteArray = byteArrayOf(),
    @ProtoNumber(8) val picHeight: Int = 0,
    @ProtoNumber(9) val picWidth: Int = 0,
    @ProtoNumber(10) val resId: ByteArray = byteArrayOf(),
    @ProtoNumber(11) val flag: ByteArray = byteArrayOf(),
    @ProtoNumber(12) val thumbUrl: String = "",
    @ProtoNumber(13) val original: Int = 0,
    @ProtoNumber(14) val bigUrl: String = "",
    @ProtoNumber(15) val origUrl: String = "",
    @ProtoNumber(16) val bizType: Int = 0,
    @ProtoNumber(17) val result: Int = 0,
    @ProtoNumber(18) val index: Int = 0,
    @ProtoNumber(19) val opFaceBuf: ByteArray = byteArrayOf(),
    // Stored as Int instead of Boolean because kotlinx.serialization.protobuf rejects varints other than 0/1.
    @ProtoNumber(20) val oldPicMd5: Int = 0,
    @ProtoNumber(21) val thumbWidth: Int = 0,
    @ProtoNumber(22) val thumbHeight: Int = 0,
    @ProtoNumber(23) val fileId: Long = 0L,
    @ProtoNumber(24) val showLen: Int = 0,
    @ProtoNumber(25) val downloadLen: Int = 0,
    @ProtoNumber(26) val url400: String = "",
    @ProtoNumber(27) val width400: Int = 0,
    @ProtoNumber(28) val height400: Int = 0,
    @ProtoNumber(29) val pbReserve: ResvAttr? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.msg.hummer.resv6.NotOnlineImageExtPb$ResvAttr
    @Serializable
    internal class ResvAttr(
        @ProtoNumber(1) val subType: Int = 0,
        @ProtoNumber(2) val customFaceType: Int = 0,
        @ProtoNumber(3) val emojiPackageId: Int = 0,
        @ProtoNumber(4) val emojiId: Int = 0,
        @ProtoNumber(5) val text: String = "",
        @ProtoNumber(8) val summary: String = "",
        @ProtoNumber(10) val emojiFrom: Int = 0,
        @ProtoNumber(20) val zplanSticker: ZPlanStickerMessageInfo? = null,
        @ProtoNumber(31) val originImageMd5: String = "",
        @ProtoNumber(34) val emojiAigcTemplateId: Int = 0,
        @ProtoNumber(35) val picExtBizType: Int = 0,
        @ProtoNumber(36) val picExtBizInfo: ByteArray = byteArrayOf(),
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.msg.hummer.resv6.NotOnlineImageExtPb$ZPlanStickerMessageInfo
        @Serializable
        internal class ZPlanStickerMessageInfo(
            @ProtoNumber(1) val actionId: Int = 0,
            @ProtoNumber(2) val actionName: String = "",
            @ProtoNumber(3) val playerNumber: Int = 0,
            @ProtoNumber(4) val actionType: Int = 0,
            @ProtoNumber(5) val peerUin: Long = 0L,
            @ProtoNumber(6) val picUrl: String = "",
            @ProtoNumber(7) val reserveInfo: String = "",
        )
    }
}
