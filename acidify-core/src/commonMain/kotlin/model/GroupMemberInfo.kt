package org.ntqqrev.acidify.model

public data class GroupMemberInfo(
    public val uin: Long,
    public val uid: String,
    public val nickname: String,
    public val card: String,
    public val role: GroupMemberRole,
    public val specialTitle: String = "",
)
