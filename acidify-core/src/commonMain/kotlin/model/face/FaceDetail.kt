package org.ntqqrev.acidify.model.face

import kotlinx.serialization.Serializable

/**
 * System face (QQ emoji / super face) metadata entry.
 */
@Serializable
public data class FaceDetail(
    public val qSid: String,
    public val qDes: String,
    public val emCode: String = "",
    public val qCid: Int = 0,
    public val aniStickerType: Int = 0,
    public val aniStickerPackId: Int = 0,
    public val aniStickerId: Int = 0,
    public val baseUrl: String = "",
    public val advUrl: String = "",
    public val emojiNameAlias: List<String> = emptyList(),
    public val aniStickerWidth: Int = 0,
    public val aniStickerHeight: Int = 0,
    public val isHide: Boolean = false,
    public val startTime: Long = 0L,
    public val endTime: Long = 0L,
    public val interactStickerPackId: Int = 0,
    public val interactStickerId: Int = 0,
)
