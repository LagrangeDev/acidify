package org.ntqqrev.acidify.model.face

import kotlinx.serialization.Serializable

/**
 * Market face package installed on the current account.
 */
@Serializable
public data class MarketFacePackage(
    public val emojiPackageId: Int,
    public val name: String,
    public val expireTime: Long,
    public val flags: Int,
    public val wordingId: Int,
    public val tabType: MarketFaceTabType,
    public val isHide: Boolean,
)
