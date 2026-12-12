package org.ntqqrev.acidify.model

public data class FriendInfo(
    public val uin: Long,
    public val uid: String,
    public val nickname: String,
    public val remark: String,
    public val categoryId: Int,
    public val categoryName: String,
    public val isDoNotDisturb: Boolean = false,
)
