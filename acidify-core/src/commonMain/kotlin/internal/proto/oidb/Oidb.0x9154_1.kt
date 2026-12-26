package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class FetchFaceDetailsReq(
    @ProtoNumber(1) val pullMoment: Int,
    @ProtoNumber(2) val pullType: Int,
    @ProtoNumber(3) val field3: Int,
    @ProtoNumber(4) val expInfo: ExpInfo? = null,
) {
    @Serializable
    internal class ExpInfo(
        @ProtoNumber(1) val expQqfaceEmojiTabExpKey: String,
    )
}

@Serializable
internal class FetchFaceDetailsResp(
    @ProtoNumber(1) val field1: Int = 0,
    @ProtoNumber(2) val normalPanel: PanelResult = PanelResult(),
    @ProtoNumber(3) val superPanel: PanelResult = PanelResult(),
    @ProtoNumber(4) val redHeartPanel: PanelResult = PanelResult(),
) {
    @Serializable
    internal class PanelResult(
        @ProtoNumber(1) val emojiList: List<EmojiList> = emptyList(),
        @ProtoNumber(2) val resourceUrl: ResourceUrl = ResourceUrl(),
    )

    @Serializable
    internal class EmojiList(
        @ProtoNumber(1) val emojiPackName: String = "",
        @ProtoNumber(2) val emojiDetail: List<Emoji> = emptyList(),
        @ProtoNumber(3) val extButton: ExtButtonInfo? = null,
        @ProtoNumber(4) val startTime: Long = 0L,
        @ProtoNumber(5) val endTime: Long = 0L,
        @ProtoNumber(6) val groupType: Int = 0,
    )

    @Serializable
    internal class ExtButtonInfo(
        @ProtoNumber(1) val enableButton: Long = 0L,
        @ProtoNumber(2) val iconUrl: String = "",
        @ProtoNumber(3) val iconScheme: String = "",
        @ProtoNumber(4) val maxLineLength: Int = 0,
    )

    @Serializable
    internal class Emoji(
        @ProtoNumber(1) val qSid: String = "",
        @ProtoNumber(2) val qDes: String = "",
        @ProtoNumber(3) val emCode: String = "",
        @ProtoNumber(4) val qCid: Int = 0,
        @ProtoNumber(5) val aniStickerType: Int = 0,
        @ProtoNumber(6) val aniStickerPackId: Int = 0,
        @ProtoNumber(7) val aniStickerId: Int = 0,
        @ProtoNumber(8) val url: ResourceUrl = ResourceUrl(),
        @ProtoNumber(9) val emojiNameAlias: List<String> = emptyList(),
        @ProtoNumber(10) val isHide: Long = 0L,
        @ProtoNumber(11) val startTime: Long = 0L,
        @ProtoNumber(12) val endTime: Long = 0L,
        @ProtoNumber(13) val aniStickerWidth: Int = 0,
        @ProtoNumber(14) val aniStickerHeight: Int = 0,
        @ProtoNumber(15) val interactStickerPackId: Int = 0,
        @ProtoNumber(16) val interactStickerId: Int = 0,
    )

    @Serializable
    internal class ResourceUrl(
        @ProtoNumber(1) val baseUrl: String = "",
        @ProtoNumber(2) val advUrl: String = "",
    )
}
