package org.ntqqrev.acidify.bot.entity

import org.ntqqrev.acidify.bot.Bot
import org.ntqqrev.acidify.model.GroupMemberInfo

public class BotGroupMember internal constructor(
    public val bot: Bot<*>,
    public val group: BotGroup,
    public val info: GroupMemberInfo,
) {
    public val uin: Long get() = info.uin
    public val uid: String get() = info.uid
    public val nickname: String get() = info.nickname
    public val card: String get() = info.card
}
