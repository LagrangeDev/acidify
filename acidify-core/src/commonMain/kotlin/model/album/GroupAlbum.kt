package org.ntqqrev.acidify.model.album

import kotlinx.serialization.Serializable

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
