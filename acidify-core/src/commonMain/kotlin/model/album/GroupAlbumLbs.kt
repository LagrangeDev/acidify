package org.ntqqrev.acidify.model.album

import kotlinx.serialization.Serializable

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
