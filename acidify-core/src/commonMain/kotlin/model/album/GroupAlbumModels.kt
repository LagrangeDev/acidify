package org.ntqqrev.acidify.model.album

import kotlinx.serialization.Serializable

/**
 * Media kind in a group album (`StMedia.type`).
 */
@Serializable
public enum class GroupAlbumMediaType(public val rawValue: Int) {
    /** Still image or animated GIF. */
    IMAGE(0),

    /** Video item. */
    VIDEO(1),

    /** Unrecognized media type. */
    UNKNOWN(-1),
    ;

    public companion object {
        public fun fromRawValue(value: Int): GroupAlbumMediaType =
            entries.firstOrNull { it.rawValue == value } ?: UNKNOWN
    }
}

/**
 * Image/video URL resolution spec (`PhotoSpec`).
 */
@Serializable
public enum class GroupAlbumPhotoSpec(public val rawValue: Int) {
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
        public fun fromRawValue(value: Int): GroupAlbumPhotoSpec =
            entries.firstOrNull { it.rawValue == value } ?: UNKNOWN
    }
}

/**
 * Permission flag for group album operations (`QunMediaRightEnum`).
 */
@Serializable
public enum class GroupAlbumRight(public val rawValue: Int) {
    NONE(0),
    ADD_ALBUM(1),
    MODIFY_ALBUM(2),
    UPLOAD_MEDIA(3),
    DELETE_MEDIA(4),
    TOP_ALBUM(5),
    DELETE_ALBUM(6),
    UNKNOWN(-1),
    ;

    public companion object {
        public fun fromRawValue(value: Int): GroupAlbumRight =
            entries.firstOrNull { it.rawValue == value } ?: UNKNOWN
    }
}

/**
 * Current user's permission set in a group album.
 */
@Serializable
public data class GroupAlbumRights(
    public val rights: List<GroupAlbumRight>,
    public val normalUpload: Boolean,
)

/**
 * User identity attached to an album, batch, or media item.
 */
@Serializable
public data class GroupAlbumUser(
    public val uin: Long,
    public val uid: String,
    public val nickname: String,
    public val portrait: String,
)

/**
 * Sized media URL tagged with its [GroupAlbumPhotoSpec].
 */
@Serializable
public data class GroupAlbumPicUrl(
    public val spec: GroupAlbumPhotoSpec,
    public val url: String,
    public val width: Int,
    public val height: Int,
)

/**
 * Location metadata attached to a group album batch or media item.
 */
@Serializable
public data class GroupAlbumLbs(
    public val location: String,
    public val address: String,
    public val latitude: Long,
    public val longitude: Long,
)

/**
 * Like summary attached to a media item.
 */
@Serializable
public data class GroupAlbumLikeInfo(
    public val key: String,
    public val count: Int,
    public val liked: Boolean,
)

/**
 * Image payload of a group album media item.
 */
@Serializable
public data class GroupAlbumImage(
    public val name: String,
    public val sloc: String,
    public val lloc: String,
    public val urls: List<GroupAlbumPicUrl>,
    public val defaultUrl: GroupAlbumPicUrl?,
    public val isGif: Boolean,
    public val hasRaw: Boolean,
)

/**
 * Video payload of a group album media item.
 */
@Serializable
public data class GroupAlbumVideo(
    public val id: String,
    public val url: String,
    public val cover: GroupAlbumImage?,
    public val width: Int,
    public val height: Int,
    public val duration: Long,
    public val urls: List<GroupAlbumPicUrl>,
)

/**
 * A single photo or video item in a group album.
 */
@Serializable
public data class GroupAlbumMedia(
    public val type: GroupAlbumMediaType,
    public val image: GroupAlbumImage?,
    public val video: GroupAlbumVideo?,
    public val desc: String,
    public val lbs: GroupAlbumLbs?,
    public val uploader: String,
    public val uploadUser: GroupAlbumUser?,
    public val batchId: Long,
    public val uploadTime: Long,
    public val uploadOrder: Int,
    public val shootTime: Long,
    public val like: GroupAlbumLikeInfo?,
    public val commentCount: Int,
    public val isLivePhoto: Boolean,
    public val clientKey: String,
    public val fileSize: Long,
)

/**
 * Metadata of a group album.
 */
@Serializable
public data class GroupAlbum(
    public val albumId: String,
    public val owner: String,
    public val name: String,
    public val desc: String,
    public val createTime: Long,
    public val modifyTime: Long,
    public val lastUploadTime: Long,
    public val uploadNumber: Long,
    public val cover: GroupAlbumMedia?,
    public val creator: GroupAlbumUser?,
    public val topFlag: Long,
    public val allowShare: Boolean,
    public val sortType: Int,
)

/**
 * Top-level group album counters returned by `GetMainPage`.
 */
@Serializable
public data class GroupAlbumMainPage(
    public val albumCount: Int,
    public val mediaCount: Int,
)

/**
 * Paginated album list for a single group.
 */
@Serializable
public data class GroupAlbumPage(
    public val albums: List<GroupAlbum>,
    public val nextAttachInfo: String?,
    public val rights: GroupAlbumRights?,
)

/**
 * Upload batch grouping media items inside an album.
 */
@Serializable
public data class GroupAlbumBatch(
    public val batchId: Long,
    public val desc: String,
    public val showTime: String,
    public val user: GroupAlbumUser?,
    public val lbs: GroupAlbumLbs?,
    public val medias: List<GroupAlbumMedia>,
    public val originUploadNumber: Long,
    public val uploadNumber: Long,
    public val subTitle: String,
    public val dayTime: Long,
)

/**
 * Paginated media response for an album, supporting bidirectional cursors.
 */
@Serializable
public data class GroupAlbumMediaPage(
    public val album: GroupAlbum?,
    public val batches: List<GroupAlbumBatch>,
    public val medias: List<GroupAlbumMedia>,
    public val prevAttachInfo: String?,
    public val nextAttachInfo: String?,
    public val mediaIndex: Int,
    public val rights: GroupAlbumRights?,
    public val totalCount: Int,
)

/**
 * Summary of a group's albums returned in the cross-group album overview.
 */
@Serializable
public data class GroupAlbumSummary(
    public val groupUin: Long,
    public val groupName: String,
    public val groupIconUrl: String,
    public val albumCount: Int,
    public val mediaCount: Int,
    public val latestPromptText: String,
    public val latestPromptUin: Long,
    public val recentMedias: List<GroupAlbumMedia>,
    public val unreadCount: Int,
    public val isTopped: Boolean,
)

/**
 * Paginated cross-group album overview list.
 */
@Serializable
public data class AllGroupAlbumPage(
    public val groups: List<GroupAlbumSummary>,
    public val nextAttachInfo: String?,
)
