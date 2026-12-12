package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.GroupMessageReactionUser

@JsExport
@JsName("GroupMessageReactionUser")
public class JsGroupMessageReactionUser internal constructor(
    public val uin: Long,
    public val nickname: String,
    public val avatarUrl: String,
)

internal fun GroupMessageReactionUser.toJs(): JsGroupMessageReactionUser = JsGroupMessageReactionUser(
    uin = uin,
    nickname = nickname,
    avatarUrl = avatarUrl,
)
