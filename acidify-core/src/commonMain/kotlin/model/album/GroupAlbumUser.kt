package org.ntqqrev.acidify.model.album

import kotlinx.serialization.Serializable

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
