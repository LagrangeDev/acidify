package org.ntqqrev.acidify.model.album

import kotlinx.serialization.Serializable

/**
 * Top-level group album counters returned by `GetMainPage`.
 */
@Serializable
public data class GroupAlbumMainPage(
    public val albumCount: Int,
    public val mediaCount: Int,
)
