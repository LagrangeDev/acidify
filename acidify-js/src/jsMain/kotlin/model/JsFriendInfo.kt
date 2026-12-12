package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.FriendInfo

@JsExport
@JsName("FriendInfo")
public class JsFriendInfo internal constructor(
    public val uin: Long,
    public val uid: String,
    public val nickname: String,
    public val remark: String,
    public val bio: String,
    public val qid: String,
    public val age: Int,
    public val gender: String,
    public val categoryId: Int,
    public val categoryName: String,
    public val isDoNotDisturb: Boolean,
)

internal fun FriendInfo.toJs(): JsFriendInfo = JsFriendInfo(
    uin = uin,
    uid = uid,
    nickname = nickname,
    remark = remark,
    bio = bio,
    qid = qid,
    age = age,
    gender = gender.toJs(),
    categoryId = categoryId,
    categoryName = categoryName,
    isDoNotDisturb = isDoNotDisturb,
)
