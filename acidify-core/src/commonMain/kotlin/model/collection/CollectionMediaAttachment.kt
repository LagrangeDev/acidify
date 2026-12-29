package org.ntqqrev.acidify.model.collection

import org.ntqqrev.acidify.spi.MediaSource

/**
 * Local media upload descriptor for creating or editing QQ collections with binary attachments.
 */
public sealed interface CollectionMediaAttachment {
    public val source: MediaSource
    public val fileName: String

    /**
     * Image attachment uploaded via `cmd 20010` + `pic.pieceup.qq.com`.
     */
    public data class Image(
        public override val source: MediaSource,
        public val width: Int,
        public val height: Int,
        public override val fileName: String = "",
        public val note: String = "",
    ) : CollectionMediaAttachment

    /**
     * File attachment uploaded via `cmd 20010` + Weiyun `/ftn_handler`.
     */
    public data class File(
        public override val source: MediaSource,
        public override val fileName: String,
    ) : CollectionMediaAttachment

    /**
     * Video attachment with an optional cover preview image
     * (uploaded via `cmd 20010` + `pic.pieceup.qq.com` and Weiyun `/ftn_handler`).
     */
    public data class Video(
        public override val source: MediaSource,
        public override val fileName: String,
        public val duration: Int,
        public val cover: MediaSource? = null,
        public val coverWidth: Int = 0,
        public val coverHeight: Int = 0,
        public val format: Int = 0,
        public val title: String = "",
    ) : CollectionMediaAttachment

    /**
     * Audio attachment whose raw bytes are inlined directly into `AddAudioCollection` (`cmd 20006`).
     */
    public data class Audio(
        public override val source: MediaSource,
        public val duration: Int,
        public override val fileName: String = "",
        public val note: String = "",
        public val stt: String = "",
    ) : CollectionMediaAttachment
}
