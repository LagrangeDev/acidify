package org.ntqqrev.acidify.model

/**
 * Friend profile metadata.
 */
public data class FriendInfo(
    public val uin: Long,
    public val uid: String,
    public val nickname: String,
    public val remark: String,
    public val bio: String = "",
    public val qid: String = "",
    public val age: Int = 0,
    public val gender: UserGender = UserGender.UNKNOWN,
    public val categoryId: Int = 0,
    public val categoryName: String = "",
    public val isDoNotDisturb: Boolean = false,
    public val isSpecialCare: Boolean = false,
    public val isSpecialCareZone: Boolean = false,
    public val specialCareRingId: String = "",
)
