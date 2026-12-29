package org.ntqqrev.acidify.model.album

import kotlinx.serialization.Serializable

/**
 * Current user's permission set in a group album.
 */
@Serializable
public data class GroupAlbumRights(
    public val rights: List<Right>,
    public val normalUpload: Boolean,
) {
    /**
     * Permission flag for group album operations (`QunMediaRightEnum`).
     */
    @Serializable
    public enum class Right(public val rawValue: Int) {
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
            public fun fromRawValue(value: Int): Right =
                entries.firstOrNull { it.rawValue == value } ?: UNKNOWN
        }
    }
}
