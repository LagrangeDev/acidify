package org.ntqqrev.acidify.model.message

/**
 * Image subtype enumeration.
 */
public enum class ImageSubType(public val underlying: Int) {
    /** Regular image. */
    NORMAL(0),

    /** Sticker / animated meme image. */
    STICKER(1),
    ;

    public companion object {
        public fun fromUnderlying(value: Int): ImageSubType =
            entries.find { it.underlying == value } ?: NORMAL
    }
}
