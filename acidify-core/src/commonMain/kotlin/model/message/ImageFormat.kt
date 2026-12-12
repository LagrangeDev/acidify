package org.ntqqrev.acidify.model.message

/**
 * Supported image format enumeration.
 */
public enum class ImageFormat(
    public val ext: String,
    public val underlying: Int,
) {
    PNG("png", 1001),
    GIF("gif", 2000),
    JPEG("jpg", 1000),
    BMP("bmp", 1005),
    WEBP("webp", 1002),
    TIFF("tiff", 1006),
    ;

    public companion object {
        public fun fromExtension(ext: String): ImageFormat? =
            entries.find { it.ext.equals(ext, ignoreCase = true) }

        public fun fromUnderlying(value: Int): ImageFormat? =
            entries.find { it.underlying == value }
    }
}
