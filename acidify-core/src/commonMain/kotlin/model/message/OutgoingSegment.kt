package org.ntqqrev.acidify.model.message

import org.ntqqrev.acidify.spi.MediaSource
import org.ntqqrev.acidify.spi.MediaSource.Companion.toMediaSource
import kotlin.time.Clock

/**
 * Segment used when building and sending an outgoing message.
 */
public sealed interface OutgoingSegment {
    /**
     * Plain text segment.
     */
    public data class Text(
        public val text: String,
    ) : OutgoingSegment {
        override fun toString(): String = text
    }

    /**
     * Mention (`@`) segment. Pass `uin = null` for `@全体成员`.
     */
    public data class Mention(
        public val uin: Long? = null,
        public val name: String,
    ) : OutgoingSegment {
        override fun toString(): String = if (name.startsWith("@")) name else "@$name"
    }

    /**
     * System or super face segment.
     */
    public data class Face(
        public val faceId: Int,
        public val isLarge: Boolean = false,
    ) : OutgoingSegment {
        override fun toString(): String = "[表情]"
    }

    /**
     * Quoted reply segment referencing a message sequence.
     *
     * In regular messages, [sequence] is fetched from the target conversation and [quote] is ignored.
     * Inside a [Forward.Node], [quote] supplies the self-contained quoted message snapshot because
     * the target conversation does not contain the original message.
     */
    public data class Reply(
        public val sequence: Long,
        public val quote: Quote? = null,
    ) : OutgoingSegment {
        override fun toString(): String = "[引用消息]"

        /**
         * Self-contained snapshot of a quoted message for [Reply] inside a [Forward.Node].
         */
        public data class Quote(
            public val senderUin: Long = 0L,
            public val senderName: String? = null,
            public val senderUid: String? = null,
            public val timestamp: Long = 0L,
            public val segments: List<OutgoingSegment> = emptyList(),
        )
    }

    /**
     * Image attachment segment.
     */
    public data class Image(
        public val raw: MediaSource,
        public val format: ImageFormat,
        public val width: Int,
        public val height: Int,
        public val subType: ImageSubType = ImageSubType.NORMAL,
        public val summary: String = "[图片]",
    ) : OutgoingSegment {
        public constructor(
            raw: ByteArray,
            format: ImageFormat,
            width: Int,
            height: Int,
            subType: ImageSubType = ImageSubType.NORMAL,
            summary: String = "[图片]",
        ) : this(
            raw = raw.toMediaSource(),
            format = format,
            width = width,
            height = height,
            subType = subType,
            summary = summary,
        )

        override fun toString(): String = summary
    }

    /**
     * SILK voice record segment.
     *
     * @property waveform Optional custom waveform amplitude samples (unsigned `0..255` per sample;
     *   out-of-range values are clamped). When `null` or empty, the default protocol waveform behavior is used.
     */
    public data class Record(
        public val rawSilk: MediaSource,
        public val duration: Long,
        public val waveform: List<Int>? = null,
    ) : OutgoingSegment {
        public constructor(
            rawSilk: ByteArray,
            duration: Long,
            waveform: List<Int>? = null,
        ) : this(
            rawSilk = rawSilk.toMediaSource(),
            duration = duration,
            waveform = waveform,
        )

        override fun toString(): String = "[语音 ${duration}s]"
    }

    /**
     * Video attachment segment with cover thumbnail.
     */
    public data class Video(
        public val raw: MediaSource,
        public val width: Int,
        public val height: Int,
        public val duration: Long,
        public val thumb: MediaSource,
        public val thumbFormat: ImageFormat,
        public val onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ) : OutgoingSegment {
        public constructor(
            raw: ByteArray,
            width: Int,
            height: Int,
            duration: Long,
            thumb: ByteArray,
            thumbFormat: ImageFormat,
            onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
        ) : this(
            raw = raw.toMediaSource(),
            width = width,
            height = height,
            duration = duration,
            thumb = thumb.toMediaSource(),
            thumbFormat = thumbFormat,
            onProgress = onProgress,
        )

        override fun toString(): String = "[视频 ${width}x${height} ${duration}s]"
    }

    /**
     * Merged forward message bundle segment.
     */
    public data class Forward(
        public val nodes: List<Node>,
        public val title: String = "群聊的聊天记录",
        public val preview: List<String> = nodes.take(4).map {
            it.senderName + ": " + it.segments.joinToString("")
        },
        public val summary: String = "查看${nodes.size}条转发消息",
        public val prompt: String = "[聊天记录]",
    ) : OutgoingSegment {
        override fun toString(): String = prompt

        /**
         * Single message node inside a merged forward bundle.
         */
        public data class Node(
            public val senderUin: Long,
            public val senderName: String,
            public val segments: List<OutgoingSegment>,
            public val timestamp: Long = Clock.System.now().epochSeconds,
            public val senderUid: String? = null,
            public val avatarUrl: String? = null,
            public val sourceGroupUin: Long? = null,
            public val sequence: Long? = null,
        )
    }

    /**
     * Market face sticker segment.
     */
    public data class MarketFace(
        public val emojiId: String,
        public val emojiPackageId: Int,
        public val key: String,
        public val summary: String = "[商城表情]",
    ) : OutgoingSegment {
        override fun toString(): String = summary
    }

    /**
     * Light app (JSON card) segment.
     */
    public data class LightApp(
        public val jsonPayload: String,
    ) : OutgoingSegment
}
