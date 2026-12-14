package org.ntqqrev.acidify.model

/**
 * Group member profile metadata.
 */
public data class GroupMemberInfo(
    public val uin: Long,
    public val uid: String,
    public val nickname: String,
    public val card: String,
    public val specialTitle: String = "",
    public val level: Int = 0,
    public val joinedAt: Long = 0L,
    public val lastSpokeAt: Long = 0L,
    public val mutedUntil: Long? = null,
    public val role: GroupMemberRole = GroupMemberRole.MEMBER,
    public val isSpecialConcerned: Boolean = false,
)
