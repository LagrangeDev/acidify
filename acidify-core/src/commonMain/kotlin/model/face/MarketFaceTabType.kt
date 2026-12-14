package org.ntqqrev.acidify.model.face

import kotlinx.serialization.Serializable

/**
 * Market face package tab category.
 */
@Serializable
public enum class MarketFaceTabType(public val value: Int) {
    /** Standard market face package. */
    NORMAL(0),

    /** Magic face package. */
    MAGIC(1),

    /** Small face package. */
    SMALL(4),

    /** H5 magic face package. */
    H5_MAGIC(5),

    /** Official face package. */
    OFFICIAL(6),

    /** Unknown category. */
    UNKNOWN(-1),
    ;

    public companion object {
        public fun from(value: Int): MarketFaceTabType = when (value) {
            3 -> NORMAL
            else -> entries.firstOrNull { it.value == value } ?: UNKNOWN
        }
    }
}
