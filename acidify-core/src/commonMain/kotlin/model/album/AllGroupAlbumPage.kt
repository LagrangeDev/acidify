package org.ntqqrev.acidify.model.album

import kotlinx.serialization.Serializable

/**
 * Paginated cross-group album overview list.
 */
@Serializable
public data class AllGroupAlbumPage(
    public val groups: List<Summary>,
    public val nextAttachInfo: String?,
) {
    /**
     * Summary of a group's albums returned in the cross-group album overview.
     */
    @Serializable
    public data class Summary(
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
}
