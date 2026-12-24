package org.ntqqrev.acidify.bot.entity

import kotlinx.atomicfu.atomic
import org.ntqqrev.acidify.bot.Bot
import org.ntqqrev.acidify.model.GroupMemberInfo
import org.ntqqrev.acidify.model.GroupMemberRole
import org.ntqqrev.acidify.model.Peer
import org.ntqqrev.acidify.model.UserInfo
import kotlin.time.Clock

/**
 * Stateful group member entity wrapping [GroupMemberInfo] with convenience operations.
 */
public class BotGroupMember internal constructor(
    public val bot: Bot<*>,
    public val group: BotGroup,
    initialInfo: GroupMemberInfo,
) {
    private val infoRef = atomic(initialInfo)

    public val info: GroupMemberInfo
        get() = infoRef.value

    public val uin: Long get() = info.uin
    public val uid: String get() = info.uid
    public val nickname: String get() = info.nickname
    public val card: String get() = info.card
    public val specialTitle: String get() = info.specialTitle
    public val level: Int get() = info.level
    public val joinedAt: Long get() = info.joinedAt
    public val lastSpokeAt: Long get() = info.lastSpokeAt
    public val mutedUntil: Long?
        get() {
            val current = Clock.System.now().epochSeconds
            return info.mutedUntil?.takeIf { it > current }
        }
    public val role: GroupMemberRole get() = info.role
    public val isSpecialConcerned: Boolean get() = info.isSpecialConcerned

    public suspend fun setCard(card: String) {
        bot.client.groups.setMemberCard(group.uin, uin, card)
        updateInfo { it.copy(card = card) }
    }

    public suspend fun setSpecialTitle(specialTitle: String) {
        bot.client.groups.setMemberSpecialTitle(group.uin, uin, specialTitle)
        updateInfo { it.copy(specialTitle = specialTitle) }
    }

    public suspend fun setAdmin(isAdmin: Boolean) {
        bot.client.groups.setMemberAdmin(group.uin, uin, isAdmin)
        updateInfo {
            it.copy(role = if (isAdmin) GroupMemberRole.ADMIN else GroupMemberRole.MEMBER)
        }
    }

    public suspend fun mute(durationSeconds: Int) {
        bot.client.groups.setMemberMute(group.uin, uin, durationSeconds)
        val newMutedUntil = if (durationSeconds > 0) {
            Clock.System.now().epochSeconds + durationSeconds
        } else {
            null
        }
        updateInfo { it.copy(mutedUntil = newMutedUntil) }
    }

    public suspend fun kick(rejectAddRequest: Boolean = false, reason: String = "") {
        bot.client.groups.kickMember(group.uin, uin, rejectAddRequest, reason)
        group.invalidateMember(uin)
        group.updateInfo { it.copy(memberCount = (it.memberCount - 1).coerceAtLeast(0)) }
    }

    public suspend fun sendNudge() {
        bot.client.groups.sendNudge(group.uin, uin)
    }

    public suspend fun sendLike(count: Int = 1) {
        bot.client.contacts.sendProfileLike(Peer.Friend(uin = uin, uid = uid), count)
    }

    public suspend fun fetchUserInfo(): UserInfo =
        bot.client.contacts.fetchUserInfo(uid)

    public suspend fun fetchAvatarUrl(): String =
        bot.client.contacts.fetchAvatarUrl(uid)

    internal fun updateInfo(transform: (GroupMemberInfo) -> GroupMemberInfo) {
        while (true) {
            val current = infoRef.value
            val next = transform(current)
            if (infoRef.compareAndSet(current, next)) return
        }
    }

    override fun toString(): String = "${card.ifEmpty { nickname }} ($uin)"
}
