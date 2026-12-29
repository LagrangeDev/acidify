package org.ntqqrev.acidify.model.album

import kotlinx.serialization.Serializable

/**
 * A single photo or video item in a group album.
 */
@Serializable
public data class GroupAlbumMedia(
    public val type: Type,
    public val image: Image?,
    public val video: Video?,
    public val desc: String,
    public val lbs: GroupAlbumLbs?,
    public val uploader: String,
    public val uploadUser: GroupAlbumUser?,
    public val batchId: Long,
    public val uploadTime: Long,
    public val uploadOrder: Int,
    public val shootTime: Long,
    public val like: LikeInfo?,
    public val commentCount: Int,
    public val isLivePhoto: Boolean,
    public val clientKey: String,
    public val fileSize: Long,
) {
    /**
     * Media kind in a group album (`StMedia.type`).
     */
    @Serializable
    public enum class Type(public val rawValue: Int) {
        /** Still image or animated GIF. */
        IMAGE(0),

        /** Video item. */
        VIDEO(1),

        /** Unrecognized media type. */
        UNKNOWN(-1),
        ;

        public companion object {
            public fun fromRawValue(value: Int): Type =
                entries.firstOrNull { it.rawValue == value } ?: UNKNOWN
        }
    }

    /**
     * Image/video URL resolution spec (`PhotoSpec`).
     */
    @Serializable
    public enum class PhotoSpec(public val rawValue: Int) {
        /** Original image. */
        ORIGIN(0),

        /** Large display image. */
        BIG(1),

        /** Medium display image. */
        MEDIUM(2),

        /** Small display image. */
        SMALL(3),

        /** Thumbnail image. */
        THUMB(4),

        /** Current display variant. */
        CURRENT(5),

        /** Download variant. */
        DOWNLOAD(6),

        /** Unrecognized spec. */
        UNKNOWN(-1),
        ;

        public companion object {
            public fun fromRawValue(value: Int): PhotoSpec =
                entries.firstOrNull { it.rawValue == value } ?: UNKNOWN
        }
    }

    /**
     * Sized media URL tagged with its [PhotoSpec].
     */
    @Serializable
    public data class PicUrl(
        public val spec: PhotoSpec,
        public val url: String,
        public val width: Int,
        public val height: Int,
    )

    /**
     * Image payload of a group album media item.
     */
    @Serializable
    public data class Image(
        public val name: String,
        public val sloc: String,
        public val lloc: String,
        public val urls: List<PicUrl>,
        public val defaultUrl: PicUrl?,
        public val isGif: Boolean,
        public val hasRaw: Boolean,
    )

    /**
     * Video payload of a group album media item.
     */
    @Serializable
    public data class Video(
        public val id: String,
        public val url: String,
        public val cover: Image?,
        public val width: Int,
        public val height: Int,
        public val duration: Long,
        public val urls: List<PicUrl>,
    )

    /**
     * Like summary attached to a media item.
     */
    @Serializable
    public data class LikeInfo(
        public val key: String,
        public val count: Int,
        public val liked: Boolean,
    )
}
