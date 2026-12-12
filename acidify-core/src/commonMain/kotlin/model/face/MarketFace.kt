package org.ntqqrev.acidify.model.face

import kotlinx.serialization.Serializable

/**
 * Single market face sticker entry.
 */
@Serializable
public data class MarketFace(
    public val emojiPackageId: Int,
    public val emojiId: String,
    public val name: String,
    public val key: String,
    public val width: Int,
    public val height: Int,
    public val isApng: Boolean,
    public val url: String,
)
