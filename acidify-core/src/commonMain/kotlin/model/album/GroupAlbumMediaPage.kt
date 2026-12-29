package org.ntqqrev.acidify.model.album

import kotlinx.serialization.Serializable

/**
 * Paginated media response for an album, supporting bidirectional cursors.
 */
@Serializable
public data class GroupAlbumMediaPage(
    public val album: GroupAlbum?,
    public val batches: List<Batch>,
    public val medias: List<GroupAlbumMedia>,
    public val prevAttachInfo: String?,
    public val nextAttachInfo: String?,
    public val mediaIndex: Int,
    public val rights: GroupAlbumRights?,
    public val totalCount: Int,
) {
    /**
     * Upload batch grouping media items inside an album.
     */
    @Serializable
    public data class Batch(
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
}
