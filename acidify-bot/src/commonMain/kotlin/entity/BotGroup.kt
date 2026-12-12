package org.ntqqrev.acidify.bot.entity

import org.ntqqrev.acidify.bot.Bot
import org.ntqqrev.acidify.bot.entity.internal.EntityCache
import org.ntqqrev.acidify.model.GroupInfo

public class BotGroup internal constructor(
    public val bot: Bot<*>,
    public val info: GroupInfo,
) {
    private val memberCache = EntityCache<Long, BotGroupMember> {
        bot.client.groups.fetchMembers(info.uin).associate { it.uin to BotGroupMember(bot, this, it) }
    }

    public val uin: Long get() = info.uin
    public val name: String get() = info.name

    public suspend fun getMembers(forceUpdate: Boolean = false): List<BotGroupMember> =
        memberCache.getAll(forceUpdate)

    public suspend fun getMember(memberUin: Long, forceUpdate: Boolean = false): BotGroupMember? =
        memberCache.get(memberUin, forceUpdate)
}
