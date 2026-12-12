package org.ntqqrev.acidify.model

/**
 * Group announcement entry.
 */
public data class GroupAnnouncement(
    public val groupUin: Long,
    public val announcementId: String,
    public val senderId: Long,
    public val time: Long,
    public val content: String,
    public val imageUrl: String?,
    public val showEditCard: Boolean,
    public val showTipWindow: Boolean,
    public val confirmRequired: Boolean,
    public val isPinned: Boolean,
    public val showToNewMember: Boolean,
)
