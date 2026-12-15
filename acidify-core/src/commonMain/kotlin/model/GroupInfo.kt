package org.ntqqrev.acidify.model

/**
 * Group profile metadata.
 */
public data class GroupInfo(
    public val uin: Long,
    public val name: String,
    public val memberCount: Int,
    public val capacity: Int,
    public val remark: String = "",
    public val createdAt: Long = 0L,
    public val description: String = "",
    public val question: String = "",
    public val announcementPreview: String = "",
    public val msgMask: GroupMsgMask = GroupMsgMask.RECEIVE_AND_NOTIFY,
    public val isWholeMuted: Boolean = false,
)
