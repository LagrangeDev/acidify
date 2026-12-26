package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class FetchFaceDetailReq(
    @ProtoNumber(1) val emojiId: String? = null,
    @ProtoNumber(2) val qzoneCode: String? = null,
    @ProtoNumber(3) val emojiInfo: EmojiInfo? = null,
) {
    @Serializable
    internal class EmojiInfo(
        @ProtoNumber(1) val idType: Int,
        @ProtoNumber(2) val emojiId: String? = null,
        @ProtoNumber(3) val qzoneCode: String? = null,
        @ProtoNumber(4) val interactEmojiId: InteractEmojiId? = null,
    )

    @Serializable
    internal class InteractEmojiId(
        @ProtoNumber(1) val interactStickerPackId: Int,
        @ProtoNumber(2) val interactStickerId: Int,
    )
}

@Serializable
internal class FetchFaceDetailResp(
    @ProtoNumber(1) val emoji: FetchFaceDetailsResp.Emoji? = null,
    @ProtoNumber(2) val needRefreshPanel: Long = 0L,
)
