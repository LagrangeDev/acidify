package org.ntqqrev.acidify.internal.proto.message.elem

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.im_msg_body$VideoFile
@Serializable
internal class VideoFile(
    @ProtoNumber(1) val fileUuid: String = "",
    @ProtoNumber(2) val fileMd5: ByteArray = byteArrayOf(),
    @ProtoNumber(3) val fileName: String = "",
    @ProtoNumber(4) val fileFormat: Int = 0,
    @ProtoNumber(5) val fileTime: Int = 0,
    @ProtoNumber(6) val fileSize: Long = 0L,
    @ProtoNumber(7) val thumbWidth: Int = 0,
    @ProtoNumber(8) val thumbHeight: Int = 0,
    @ProtoNumber(9) val thumbFileMd5: ByteArray = byteArrayOf(),
    @ProtoNumber(10) val source: ByteArray = byteArrayOf(),
    @ProtoNumber(11) val thumbFileSize: Long = 0L,
    @ProtoNumber(12) val busiType: Int = 0,
    @ProtoNumber(13) val fromChatType: Int = 0,
    @ProtoNumber(14) val toChatType: Int = 0,
    @ProtoNumber(15) val boolSupportProgressive: Boolean = false,
    @ProtoNumber(16) val fileWidth: Int = 0,
    @ProtoNumber(17) val fileHeight: Int = 0,
    @ProtoNumber(18) val subBusiType: Int = 0,
    @ProtoNumber(19) val videoAttr: Int = 0,
    @ProtoNumber(20) val bytesThumbFileUrls: List<ByteArray> = emptyList(),
    @ProtoNumber(21) val bytesVideoFileUrls: List<ByteArray> = emptyList(),
    @ProtoNumber(22) val thumbDownloadFlag: Int = 0,
    @ProtoNumber(23) val videoDownloadFlag: Int = 0,
    @ProtoNumber(24) val pbReserve: ResvAttr? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.msg.hummer.resv.videoFile$ResvAttr
    @Serializable
    internal class ResvAttr(
        @ProtoNumber(1) val hotVideoIcon: String = "",
        @ProtoNumber(2) val hotVideoTitle: String = "",
        @ProtoNumber(3) val hotVideoUrl: String = "",
        @ProtoNumber(4) val hotVideoIconSub: String = "",
        @ProtoNumber(5) val specialVideoType: Int = 0,
        @ProtoNumber(6) val dynamicText: String = "",
        @ProtoNumber(7) val msgTailType: Int = 0,
        @ProtoNumber(8) val redEnvelopeType: Int = 0,
        @ProtoNumber(9) val shortVideoId: String = "",
        @ProtoNumber(10) val animojiModelId: String = "",
        @ProtoNumber(11) val longVideoKandianType: Int = 0,
        @ProtoNumber(12) val source: Int = 0,
        @ProtoNumber(13) val cameraTemplateId: String = "",
        @ProtoNumber(14) val cameraTemplateName: String = "",
        @ProtoNumber(15) val embedVideo: Int = 0,
        @ProtoNumber(16) val sourceCodecFormat: Int = 0,
        @ProtoNumber(17) val originalVideoMd5: ByteArray = byteArrayOf(),
    )
}
