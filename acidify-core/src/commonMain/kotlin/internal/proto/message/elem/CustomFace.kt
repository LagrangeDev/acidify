package org.ntqqrev.acidify.internal.proto.message.elem

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.nt_im_msg_body$CustomFace
@Serializable
internal class CustomFace(
    @ProtoNumber(1) val guid: ByteArray = byteArrayOf(),
    @ProtoNumber(2) val filePath: String = "",
    @ProtoNumber(3) val shortcut: String = "",
    @ProtoNumber(4) val buffer: ByteArray = byteArrayOf(),
    @ProtoNumber(5) val flag: ByteArray = byteArrayOf(),
    @ProtoNumber(6) val oldData: ByteArray = byteArrayOf(),
    @ProtoNumber(7) val fileId: Long = 0L,
    @ProtoNumber(8) val serverIp: Int = 0,
    @ProtoNumber(9) val serverPort: Int = 0,
    @ProtoNumber(10) val fileType: Int = 0,
    @ProtoNumber(11) val signature: ByteArray = byteArrayOf(),
    @ProtoNumber(12) val useful: Int = 0,
    @ProtoNumber(13) val md5: ByteArray = byteArrayOf(),
    @ProtoNumber(14) val thumbUrl: String = "",
    @ProtoNumber(15) val bigUrl: String = "",
    @ProtoNumber(16) val origUrl: String = "",
    @ProtoNumber(17) val bizType: Int = 0,
    @ProtoNumber(18) val repeatIndex: Int = 0,
    @ProtoNumber(19) val repeatImage: Int = 0,
    @ProtoNumber(20) val imageType: Int = 0,
    @ProtoNumber(21) val index: Int = 0,
    @ProtoNumber(22) val width: Int = 0,
    @ProtoNumber(23) val height: Int = 0,
    @ProtoNumber(24) val source: Int = 0,
    @ProtoNumber(25) val size: Int = 0,
    @ProtoNumber(26) val origin: Int = 0,
    @ProtoNumber(27) val thumbWidth: Int = 0,
    @ProtoNumber(28) val thumbHeight: Int = 0,
    @ProtoNumber(29) val showLen: Int = 0,
    @ProtoNumber(30) val downloadLen: Int = 0,
    @ProtoNumber(31) val x400Url: String = "",
    @ProtoNumber(32) val x400Width: Int = 0,
    @ProtoNumber(33) val x400Height: Int = 0,
    @ProtoNumber(34) val pbReserve: ResvAttr? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.msg.hummer.resv3.CustomFaceExtPb$ResvAttr
    @Serializable
    internal class ResvAttr(
        @ProtoNumber(1) val subType: Int = 0,
        @ProtoNumber(2) val customFaceType: Int = 0,
        @ProtoNumber(3) val emojiPackageId: Int = 0,
        @ProtoNumber(4) val emojiId: Int = 0,
        @ProtoNumber(5) val text: String = "",
        @ProtoNumber(9) val summary: String = "",
        @ProtoNumber(10) val emojiFrom: Int = 0,
        @ProtoNumber(20) val downloadIndex: ByteArray = byteArrayOf(),
        @ProtoNumber(21) val zplanSticker: ZPlanStickerMessageInfo? = null,
        @ProtoNumber(31) val originImageMd5: String = "",
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.msg.hummer.resv3.CustomFaceExtPb$ZPlanStickerMessageInfo
        @Serializable
        internal class ZPlanStickerMessageInfo(
            @ProtoNumber(1) val actionId: Int = 0,
            @ProtoNumber(2) val actionName: String = "",
            @ProtoNumber(3) val playerNumber: Int = 0,
            @ProtoNumber(4) val actionType: Int = 0,
            @ProtoNumber(5) val peerUin: Long = 0L,
            @ProtoNumber(6) val picUrl: String = "",
            @ProtoNumber(7) val reserveInfo: String = "",
            @ProtoNumber(8) val memeWidth: Int = 0,
            @ProtoNumber(9) val memeHeight: Int = 0,
        )
    }
}
