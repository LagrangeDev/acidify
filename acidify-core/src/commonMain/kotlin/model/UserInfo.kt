package org.ntqqrev.acidify.model

/**
 * Detailed user profile information.
 */
public data class UserInfo(
    public val uin: Long,
    public val nickname: String,
    public val bio: String,
    public val gender: UserGender,
    public val remark: String,
    public val level: Int,
    public val country: String,
    public val city: String,
    public val school: String,
    public val registerTime: Long,
    public val age: Int,
    public val qid: String,
    public val avatarUrl: String = "",
)
