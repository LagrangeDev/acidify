package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.UserInfo

@JsExport
@JsName("UserInfo")
public class JsUserInfo internal constructor(
    public val uin: Long,
    public val nickname: String,
    public val bio: String,
    public val gender: String,
    public val remark: String,
    public val level: Int,
    public val country: String,
    public val city: String,
    public val school: String,
    public val registerTime: Long,
    public val age: Int,
    public val qid: String,
    public val avatarUrl: String,
)

internal fun UserInfo.toJs(): JsUserInfo = JsUserInfo(
    uin = uin,
    nickname = nickname,
    bio = bio,
    gender = gender.toJs(),
    remark = remark,
    level = level,
    country = country,
    city = city,
    school = school,
    registerTime = registerTime,
    age = age,
    qid = qid,
    avatarUrl = avatarUrl,
)
