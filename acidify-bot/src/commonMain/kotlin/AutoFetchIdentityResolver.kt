package org.ntqqrev.acidify.bot

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.spi.IdentityResolver
import org.ntqqrev.acidify.spi.InMemoryIdentityResolver

/**
 * Convenience [IdentityResolver] for bots that caches `(uin, uid)` pairs in memory
 * and lazily falls back to [Bot.getFriends], [Bot.getGroupMembers], or
 * [org.ntqqrev.acidify.api.ContactApi.fetchUserInfo] when a mapping is missing.
 *
 * Can be constructed before [AcidifyClient] / [Bot] via [botProvider] or late-bound via [attach].
 */
public class AutoFetchIdentityResolver(
    private val delegate: IdentityResolver = InMemoryIdentityResolver(),
    private val botProvider: (() -> Bot<*>?)? = null,
) : IdentityResolver by delegate {
    private val attachedBot = atomic<Bot<*>?>(null)
    private val attachedClient = atomic<AcidifyClient<*>?>(null)

    public fun attach(bot: Bot<*>) {
        attachedBot.value = bot
        attachedClient.value = bot.client
    }

    public fun attach(client: AcidifyClient<*>) {
        attachedClient.value = client
    }

    override suspend fun resolveUid(uin: Long, groupHint: Long?): String? {
        if (uin <= 0L) return null
        delegate.resolveUid(uin, groupHint)?.takeIf { it.isNotEmpty() }?.let { return it }

        val bot = currentBot()
        val client = bot?.client ?: attachedClient.value ?: return null
        if (uin == client.session.uin && client.session.uid.isNotEmpty()) {
            delegate.record(uin, client.session.uid)
            return client.session.uid
        }

        return try {
            if (groupHint != null) {
                if (bot != null) {
                    val group = bot.getGroup(groupHint)
                    if (group != null) {
                        val member = group.getMember(uin)
                        if (member != null && member.uid.isNotEmpty()) {
                            delegate.record(member.uin, member.uid)
                            return member.uid
                        }
                        return delegate.resolveUid(uin, groupHint)
                    }
                }
                val members = client.groups.fetchMembers(groupHint)
                delegate.recordAll(members.map { it.uin to it.uid })
            } else {
                if (bot != null) {
                    val friend = bot.getFriend(uin)
                    if (friend != null && friend.uid.isNotEmpty()) {
                        delegate.record(friend.uin, friend.uid)
                        return friend.uid
                    }
                    return delegate.resolveUid(uin, groupHint)
                }
                val friends = client.contacts.fetchFriends()
                delegate.recordAll(friends.map { it.uin to it.uid })
            }
            delegate.resolveUid(uin, groupHint)
        } catch (e: Exception) {
            if (e is CancellationException) {
                currentCoroutineContext().ensureActive()
            }
            null
        }
    }

    override suspend fun resolveUin(uid: String): Long? {
        if (uid.isEmpty()) return null
        delegate.resolveUin(uid)?.takeIf { it > 0L }?.let { return it }

        val client = currentBot()?.client ?: attachedClient.value ?: return null
        if (uid == client.session.uid && client.session.uin > 0L) {
            delegate.record(client.session.uin, uid)
            return client.session.uin
        }

        return try {
            val info = client.contacts.fetchUserInfo(uid)
            if (info.uin > 0L) {
                delegate.record(info.uin, uid)
                info.uin
            } else {
                null
            }
        } catch (e: Exception) {
            if (e is CancellationException) {
                currentCoroutineContext().ensureActive()
            }
            null
        }
    }

    private fun currentBot(): Bot<*>? = attachedBot.value ?: botProvider?.invoke()
}
