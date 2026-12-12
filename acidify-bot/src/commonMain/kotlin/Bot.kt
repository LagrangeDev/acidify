package org.ntqqrev.acidify.bot

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.api.AndroidAuthApi
import org.ntqqrev.acidify.api.AuthApi
import org.ntqqrev.acidify.api.PcAuthApi
import org.ntqqrev.acidify.bot.entity.BotFriend
import org.ntqqrev.acidify.bot.entity.BotGroup
import org.ntqqrev.acidify.bot.entity.internal.EntityCache
import org.ntqqrev.acidify.bot.event.BotEvent
import org.ntqqrev.acidify.bot.message.OutgoingMessageBuilder
import org.ntqqrev.acidify.model.Peer
import org.ntqqrev.acidify.model.message.SendMessageResult

public typealias PcBot = Bot<PcAuthApi>
public typealias AndroidBot = Bot<AndroidAuthApi>

/**
 * Opinionated, stateful bot facade built exclusively on top of [AcidifyClient]'s public API.
 *
 * Works identically for PC and Android/Harmony via [Bot]<*>, while protocol-specific login flows
 * remain compile-time checked on [PcBot] and [AndroidBot].
 */
public class Bot<out A : AuthApi>(
    public val client: AcidifyClient<A>,
    public val botConfig: BotConfig = BotConfig(),
) {
    private val friendCache = EntityCache<Long, BotFriend> {
        client.contacts.fetchFriends().associate { it.uin to BotFriend(this, it) }
    }

    private val groupCache = EntityCache<Long, BotGroup> {
        client.groups.fetchGroups().associate { it.uin to BotGroup(this, it) }
    }

    private val eventsMut = MutableSharedFlow<BotEvent>(
        extraBufferCapacity = 100,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    public val events: SharedFlow<BotEvent> = eventsMut.asSharedFlow()

    public suspend fun shutdown() {
        client.close()
    }

    public suspend fun getFriends(forceUpdate: Boolean = false): List<BotFriend> =
        friendCache.getAll(forceUpdate)

    public suspend fun getFriend(uin: Long, forceUpdate: Boolean = false): BotFriend? =
        friendCache.get(uin, forceUpdate)

    public suspend fun getGroups(forceUpdate: Boolean = false): List<BotGroup> =
        groupCache.getAll(forceUpdate)

    public suspend fun getGroup(uin: Long, forceUpdate: Boolean = false): BotGroup? =
        groupCache.get(uin, forceUpdate)

    public suspend fun sendFriendMessage(
        friendUin: Long,
        block: OutgoingMessageBuilder.() -> Unit,
    ): SendMessageResult {
        val segments = OutgoingMessageBuilder().apply(block).segments
        return client.messages.send(Peer.Friend(friendUin), segments)
    }

    public suspend fun sendGroupMessage(
        groupUin: Long,
        block: OutgoingMessageBuilder.() -> Unit,
    ): SendMessageResult {
        val segments = OutgoingMessageBuilder().apply(block).segments
        return client.messages.send(Peer.Group(groupUin), segments)
    }
}
