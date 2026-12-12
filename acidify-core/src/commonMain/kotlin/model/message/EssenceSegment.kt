package org.ntqqrev.acidify.model.message

/**
 * Segment inside a group essence message.
 */
public sealed interface EssenceSegment {
    /**
     * Plain text segment.
     */
    public data class Text(
        public val text: String,
    ) : EssenceSegment {
        override fun toString(): String = text
    }

    /**
     * QQ face segment.
     */
    public data class Face(
        public val faceId: Int,
    ) : EssenceSegment {
        override fun toString(): String = "[表情 $faceId]"
    }

    /**
     * Image segment.
     */
    public data class Image(
        public val imageUrl: String,
    ) : EssenceSegment {
        override fun toString(): String = "[图片]"
    }

    /**
     * Video segment.
     */
    public data class Video(
        public val thumbnailUrl: String,
    ) : EssenceSegment {
        override fun toString(): String = "[视频]"
    }
}
