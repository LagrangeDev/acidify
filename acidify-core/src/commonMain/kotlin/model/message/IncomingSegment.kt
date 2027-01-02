package org.ntqqrev.acidify.model.message

import org.ntqqrev.acidify.internal.proto.message.media.FileInfo

/**
 * Segment inside a received message.
 */
public sealed interface IncomingSegment {
    /**
     * Plain text segment, optionally accompanied by link preview metadata.
     */
    public data class Text(
        public val text: String,
        public val urlRichInfo: UrlRichInfo? = null,
    ) : IncomingSegment {
        override fun toString(): String = text

        /**
         * Rich link preview metadata attached to a text segment.
         */
        public data class UrlRichInfo(
            public val title: String,
            public val desc: String,
            public val icon: String,
            public val isDefaultPicture: Boolean,
        )
    }

    /**
     * Mention (`@`) segment. `uin` and `uid` are `null` for `@全体成员`.
     */
    public data class Mention(
        public val uin: Long? = null,
        public val uid: String? = null,
        public val name: String,
    ) : IncomingSegment {
        override fun toString(): String = name
    }

    /**
     * System or super face segment.
     */
    public data class Face(
        public val faceId: Int,
        public val summary: String = "",
        public val isLarge: Boolean = false,
    ) : IncomingSegment {
        override fun toString(): String = summary
    }

    /**
     * Quoted reply segment.
     */
    public data class Reply(
        public val sequence: Long,
        public val senderUin: Long = 0L,
        public val senderName: String? = null,
        public val timestamp: Long = 0L,
        public val segments: List<IncomingSegment> = emptyList(),
    ) : IncomingSegment {
        override fun toString(): String = "[引用消息]"
    }

    /**
     * Image attachment segment.
     */
    public data class Image(
        public val fileId: String,
        public val width: Int,
        public val height: Int,
        public val subType: ImageSubType,
        public val summary: String,
    ) : IncomingSegment {
        override fun toString(): String = summary
    }

    /**
     * Voice record segment.
     *
     * @property waveform Unsigned amplitude samples (`0..255`) carried by the voice message,
     *   or empty if the sender omitted waveform data.
     */
    public data class Record(
        public val fileId: String,
        public val duration: Int,
        public val waveform: List<Int> = emptyList(),
    ) : IncomingSegment {
        internal var fileInfo: FileInfo? = null

        override fun toString(): String = "[语音 ${duration}s]"
    }

    /**
     * Video attachment segment.
     */
    public data class Video(
        public val fileId: String,
        public val duration: Int,
        public val width: Int,
        public val height: Int,
        public val thumbFileId: String? = null,
    ) : IncomingSegment {
        override fun toString(): String = "[视频 ${width}x${height} ${duration}s]"
    }

    /**
     * File attachment segment.
     */
    public data class File(
        public val fileId: String,
        public val fileName: String,
        public val fileSize: Long,
        public val fileHash: String? = null,
    ) : IncomingSegment {
        override fun toString(): String = "[文件 $fileName]"
    }

    /**
     * Merged forward message bundle segment.
     */
    public data class Forward(
        public val resId: String,
        public val title: String,
        public val preview: List<String>,
        public val summary: String,
    ) : IncomingSegment {
        override fun toString(): String = "[转发消息]"
    }

    /**
     * Market face sticker segment.
     */
    public data class MarketFace(
        public val url: String,
        public val summary: String,
        public val emojiId: String,
        public val emojiPackageId: Int,
        public val key: String,
    ) : IncomingSegment {
        override fun toString(): String = summary
    }

    /**
     * Light app (JSON card) segment.
     */
    public data class LightApp(
        public val appName: String,
        public val jsonPayload: String,
    ) : IncomingSegment {
        override fun toString(): String = "[卡片消息 $appName]"
    }

    /**
     * Markdown message segment.
     */
    public data class Markdown(
        public val content: String,
    ) : IncomingSegment {
        override fun toString(): String = content
    }
}
