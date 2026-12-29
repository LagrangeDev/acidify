package org.ntqqrev.acidify.model.album

import kotlinx.serialization.Serializable

/**
 * Paginated album list for a single group.
 */
@Serializable
public data class GroupAlbumPage(
    public val albums: List<GroupAlbum>,
    public val nextAttachInfo: String?,
    public val rights: GroupAlbumRights?,
)
