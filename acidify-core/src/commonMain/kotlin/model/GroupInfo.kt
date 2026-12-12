package org.ntqqrev.acidify.model

public data class GroupInfo(
    public val uin: Long,
    public val name: String,
    public val memberCount: Int,
    public val capacity: Int,
    public val msgMask: GroupMsgMask = GroupMsgMask.RECEIVE_AND_NOTIFY,
)
