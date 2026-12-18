package org.ntqqrev.acidify.model.face

import kotlinx.serialization.Serializable

/**
 * Favorite custom face entry (either an uploaded custom image or a favorited single market face).
 */
@Serializable
public data class CustomFace(
    public val url: String,
    public val resId: String,
    public val md5: String,
    public val isMarketFace: Boolean,
    public val emojiPackageId: Int?,
    public val emojiId: String?,
    public val desc: String = "",
)
