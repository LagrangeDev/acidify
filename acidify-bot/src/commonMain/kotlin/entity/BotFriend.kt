package org.ntqqrev.acidify.bot.entity

import org.ntqqrev.acidify.bot.Bot
import org.ntqqrev.acidify.model.FriendInfo

public class BotFriend internal constructor(
    public val bot: Bot<*>,
    public val info: FriendInfo,
) {
    public val uin: Long get() = info.uin
    public val uid: String get() = info.uid
    public val nickname: String get() = info.nickname
    public val remark: String get() = info.remark
}
