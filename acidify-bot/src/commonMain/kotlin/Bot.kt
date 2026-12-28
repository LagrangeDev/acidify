package org.ntqqrev.acidify.bot

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.ConnectionState
import org.ntqqrev.acidify.api.AndroidAuthApi
import org.ntqqrev.acidify.api.AuthApi
import org.ntqqrev.acidify.api.PcAuthApi
import org.ntqqrev.acidify.bot.entity.BotFriend
import org.ntqqrev.acidify.bot.entity.BotGroup
import org.ntqqrev.acidify.bot.entity.BotGroupMember
import org.ntqqrev.acidify.bot.entity.internal.EntityCache
import org.ntqqrev.acidify.bot.event.BotEvent
import org.ntqqrev.acidify.bot.event.internal.EventEnricher
import org.ntqqrev.acidify.bot.message.OutgoingMessageBuilder
import org.ntqqrev.acidify.model.*
import org.ntqqrev.acidify.model.dataline.DatalineDeviceType
import org.ntqqrev.acidify.model.dataline.DatalineFileDownloadInfo
import org.ntqqrev.acidify.model.dataline.DatalineFileSendResult
import org.ntqqrev.acidify.model.dataline.DatalineSendResult
import org.ntqqrev.acidify.model.face.FaceDetail
import org.ntqqrev.acidify.model.face.SystemFaceCatalog
import org.ntqqrev.acidify.model.message.*
import org.ntqqrev.acidify.spi.MediaSource
import kotlin.time.Clock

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
    internal val logger = client.createLogger("Bot")

    private val friendCache: EntityCache<Long, BotFriend> = EntityCache {
        fetchFriendsInternal()
    }

    private val groupCache: EntityCache<Long, BotGroup> = EntityCache {
        fetchGroupsInternal()
    }

    public val faceCatalog: FaceCatalogCache =
        (client.config.faceDetailProvider as? FaceCatalogCache)?.also {
            it.attach(client)
        } ?: FaceCatalogCache(client, botConfig.faceRefreshInterval)

    private val eventsMut = MutableSharedFlow<BotEvent>(
        extraBufferCapacity = 100,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    public val events: SharedFlow<BotEvent> = eventsMut.asSharedFlow()

    private val eventEnricher = EventEnricher(this)
    private val reconnectSupervisor = ReconnectSupervisor(this)
    private val runtimeStarted = atomic(false)

    public val uin: Long
        get() = client.uin

    public val uid: String
        get() = client.uid

    public val connectionState: StateFlow<ConnectionState>
        get() = client.connectionState

    public val isOnline: Boolean
        get() = client.connectionState.value is ConnectionState.Online

    init {
        val resolver = client.config.identityResolver
        if (resolver is AutoFetchIdentityResolver) {
            resolver.attach(this)
        }
        if (botConfig.autoStartRuntime) {
            startRuntime()
        }
    }

    public fun startRuntime() {
        if (!runtimeStarted.compareAndSet(expect = false, update = true)) return
        eventEnricher.start(client.scope)
        reconnectSupervisor.start(client.scope)
        faceCatalog.start(client.scope)
    }

    public suspend fun offline() {
        reconnectSupervisor.onManualOffline()
        client.auth.offline()
    }

    public suspend fun shutdown() {
        reconnectSupervisor.requestShutdown()
        faceCatalog.stop()
        eventEnricher.stop()
        reconnectSupervisor.stop()
        runtimeStarted.value = false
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

    public suspend fun getGroupMembers(groupUin: Long, forceUpdate: Boolean = false): List<BotGroupMember>? =
        getGroup(groupUin)?.getMembers(forceUpdate)

    public suspend fun getGroupMember(
        groupUin: Long,
        memberUin: Long,
        forceUpdate: Boolean = false,
    ): BotGroupMember? = getGroup(groupUin)?.getMember(memberUin, forceUpdate)

    public suspend fun getUinByUid(uid: String): Long =
        resolveUin(uid) ?: throw NoSuchElementException("Unable to resolve uin for uid $uid")

    public suspend fun getUidByUin(uin: Long, groupHint: Long? = null): String {
        if (uin == client.session.uin && client.session.uid.isNotEmpty()) {
            return client.session.uid
        }
        val resolver = client.config.identityResolver
        resolver.resolveUid(uin, groupHint)?.takeIf { it.isNotEmpty() }?.let { return it }

        if (resolver !is AutoFetchIdentityResolver) {
            if (groupHint != null) {
                val _ = getGroupMembers(groupHint)
            } else {
                val _ = getFriends()
            }
            resolver.resolveUid(uin, groupHint)?.takeIf { it.isNotEmpty() }?.let { return it }
        }
        throw NoSuchElementException("Unable to resolve uid for uin $uin")
    }

    public suspend fun getFaceDetail(
        faceId: String,
        fetchIfMissing: Boolean = true,
    ): FaceDetail? {
        faceCatalog.getFaceDetail(faceId)?.let { return it }
        return if (fetchIfMissing) {
            faceCatalog.fetchFaceDetail(faceId)
        } else {
            null
        }
    }

    public suspend fun getFaceDetail(
        faceId: Int,
        fetchIfMissing: Boolean = true,
    ): FaceDetail? = getFaceDetail(faceId.toString(), fetchIfMissing)

    public suspend fun getFaceDetails(forceUpdate: Boolean = false): List<FaceDetail> =
        faceCatalog.getAll(forceUpdate)

    public suspend fun getSystemFaceCatalog(forceUpdate: Boolean = false): SystemFaceCatalog? =
        faceCatalog.getCatalog(forceUpdate)

    public suspend fun sendMessage(
        peer: Peer,
        options: SendMessageOptions = SendMessageOptions(),
        block: OutgoingMessageBuilder.() -> Unit,
    ): SendMessageResult {
        val segments = OutgoingMessageBuilder().apply(block).segments
        return sendMessage(peer, segments, options)
    }

    public suspend fun sendMessage(
        peer: Peer,
        segments: List<OutgoingSegment>,
        options: SendMessageOptions = SendMessageOptions(),
    ): SendMessageResult = client.messages.send(resolvePeer(peer), segments, options)

    public suspend fun sendFriendMessage(
        friendUin: Long,
        options: SendMessageOptions = SendMessageOptions(),
        block: OutgoingMessageBuilder.() -> Unit,
    ): SendMessageResult {
        val segments = OutgoingMessageBuilder().apply(block).segments
        return sendFriendMessage(friendUin, segments, options)
    }

    public suspend fun sendFriendMessage(
        friendUin: Long,
        segments: List<OutgoingSegment>,
        options: SendMessageOptions = SendMessageOptions(),
    ): SendMessageResult = sendMessage(Peer.Friend(friendUin), segments, options)

    public suspend fun sendGroupMessage(
        groupUin: Long,
        options: SendMessageOptions = SendMessageOptions(),
        block: OutgoingMessageBuilder.() -> Unit,
    ): SendMessageResult {
        val segments = OutgoingMessageBuilder().apply(block).segments
        return sendGroupMessage(groupUin, segments, options)
    }

    public suspend fun sendGroupMessage(
        groupUin: Long,
        segments: List<OutgoingSegment>,
        options: SendMessageOptions = SendMessageOptions(),
    ): SendMessageResult = client.messages.send(Peer.Group(groupUin), segments, options)

    public suspend fun fetchForwardedMessages(resId: String): List<ForwardedMessage> =
        client.messages.fetchForwardedMessages(resId)

    public suspend fun requestVoiceTranscription(
        peer: Peer,
        sequence: Long,
        requestId: Long? = null,
        aiVoice: Boolean = false,
    ): VoiceTranscriptionRequestResult =
        client.messages.requestVoiceTranscription(resolvePeer(peer), sequence, requestId, aiVoice)

    public suspend fun clickInlineKeyboardButton(
        peer: Peer,
        botAppId: Long,
        messageSequence: Long,
        buttonId: String,
        callbackData: String = "",
    ): InlineKeyboardClickResult =
        client.messages.clickInlineKeyboardButton(peer, botAppId, messageSequence, buttonId, callbackData)

    public suspend fun getMediaDownloadUrl(resourceId: String): String =
        client.media.getDownloadUrl(resourceId)

    public suspend fun getRecordDownloadUrl(
        resourceId: String,
        format: RecordFormat = RecordFormat.ORIGINAL_SILK,
    ): String = client.media.getRecordDownloadUrl(resourceId, format)

    public suspend fun getVideoThumbnailUrl(resourceId: String): String =
        client.media.getVideoThumbnailUrl(resourceId)

    public suspend fun sendDatalineText(
        target: DatalineDeviceType,
        text: String,
    ): DatalineSendResult = client.dataline.sendText(target, text)

    public suspend fun sendDatalineMessage(
        target: DatalineDeviceType,
        block: OutgoingMessageBuilder.() -> Unit,
    ): DatalineSendResult {
        val segments = OutgoingMessageBuilder().apply(block).segments
        return client.dataline.sendMessage(target, segments)
    }

    public suspend fun sendDatalineMessage(
        target: DatalineDeviceType,
        segments: List<OutgoingSegment>,
    ): DatalineSendResult = client.dataline.sendMessage(target, segments)

    public suspend fun sendDatalineFile(
        target: DatalineDeviceType,
        fileName: String,
        source: MediaSource,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): DatalineFileSendResult = client.dataline.sendFile(target, fileName, source, onProgress)

    public suspend fun sendDatalineFile(
        target: DatalineDeviceType,
        fileName: String,
        data: ByteArray,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): DatalineFileSendResult = client.dataline.sendFile(target, fileName, data, onProgress)

    public suspend fun markDatalineRead(
        target: DatalineDeviceType,
        timestamp: Long = Clock.System.now().epochSeconds,
    ) {
        client.dataline.markRead(target, timestamp)
    }

    public suspend fun getDatalineFileDownloadInfo(
        fileId: String,
        ownerType: Int = 2,
    ): DatalineFileDownloadInfo = client.dataline.getFileDownloadInfo(fileId, ownerType)

    public suspend fun getDatalineFileDownloadUrl(
        fileId: String,
        ownerType: Int = 2,
    ): String = client.dataline.getFileDownloadUrl(fileId, ownerType)

    public suspend fun fetchUserInfo(uin: Long): UserInfo =
        client.contacts.fetchUserInfo(uin)

    public suspend fun fetchUserInfo(uid: String): UserInfo =
        client.contacts.fetchUserInfo(uid)

    public suspend fun fetchAvatarUrl(uin: Long): String =
        client.contacts.fetchAvatarUrl(uin)

    public suspend fun fetchAvatarUrl(uid: String): String =
        client.contacts.fetchAvatarUrl(uid)

    public suspend fun sendProfileLike(targetUin: Long, count: Int = 1) {
        val cachedUid = getCachedFriend(targetUin)?.uid
        if (!cachedUid.isNullOrEmpty()) {
            client.contacts.sendProfileLike(Peer.Friend(targetUin, cachedUid), count)
        } else {
            client.contacts.sendProfileLike(targetUin, count)
        }
    }

    public suspend fun setNickname(nickname: String) {
        client.contacts.setNickname(nickname)
    }

    public suspend fun setBio(bio: String) {
        client.contacts.setBio(bio)
    }

    public suspend fun setAvatar(source: MediaSource) {
        client.contacts.setAvatar(source)
    }

    public suspend fun setAvatar(data: ByteArray) {
        client.contacts.setAvatar(data)
    }

    public suspend fun fetchPins(): PinnedChats =
        client.contacts.fetchPins()

    public suspend fun fetchFriendCategories(): List<FriendCategory> =
        client.contacts.fetchFriendCategories()

    public suspend fun createFriendCategory(name: String, sortId: Int? = null): FriendCategory =
        client.contacts.createFriendCategory(name, sortId)

    public suspend fun deleteFriendCategory(categoryId: Int) {
        client.contacts.deleteFriendCategory(categoryId)
        invalidateFriends()
    }

    public suspend fun renameFriendCategory(categoryId: Int, name: String) {
        client.contacts.renameFriendCategory(categoryId, name)
        invalidateFriends()
    }

    public suspend fun reorderFriendCategories(categoryIds: List<Int>) {
        client.contacts.reorderFriendCategories(categoryIds)
    }

    public suspend fun fetchFriendRequests(
        isFiltered: Boolean = false,
        limit: Int = 20,
    ): List<FriendRequest> = client.contacts.fetchFriendRequests(isFiltered, limit)

    public suspend fun acceptFriendRequest(
        initiatorUid: String,
        isFiltered: Boolean = false,
    ) {
        client.contacts.acceptFriendRequest(initiatorUid, isFiltered)
        invalidateFriends()
    }

    public suspend fun rejectFriendRequest(
        initiatorUid: String,
        isFiltered: Boolean = false,
    ) {
        client.contacts.rejectFriendRequest(initiatorUid, isFiltered)
    }

    public suspend fun fetchGroupNotifications(
        isFiltered: Boolean = false,
        startSequence: Long? = null,
        count: Int = 20,
    ): Pair<List<GroupNotification>, Long?> =
        client.groups.fetchNotifications(isFiltered, startSequence, count)

    public suspend fun setGroupJoinRequest(
        groupUin: Long,
        notificationSeq: Long,
        isFiltered: Boolean = false,
        accept: Boolean = true,
        reason: String = "",
        eventType: Int = 1,
    ) {
        client.groups.setJoinRequest(
            groupUin = groupUin,
            notificationSeq = notificationSeq,
            isFiltered = isFiltered,
            accept = accept,
            reason = reason,
            eventType = eventType,
        )
        if (accept) {
            getCachedGroup(groupUin)?.invalidateMembers()
        }
    }

    public suspend fun setGroupRequest(
        groupUin: Long,
        sequence: Long,
        eventType: Int,
        accept: Boolean,
        isFiltered: Boolean = false,
        reason: String = "",
    ) {
        client.groups.setGroupRequest(
            groupUin = groupUin,
            sequence = sequence,
            eventType = eventType,
            accept = accept,
            isFiltered = isFiltered,
            reason = reason,
        )
        if (accept) {
            getCachedGroup(groupUin)?.invalidateMembers()
        }
    }

    public suspend fun setGroupInvitation(
        groupUin: Long,
        invitationSeq: Long,
        accept: Boolean,
    ) {
        client.groups.setGroupInvitation(groupUin, invitationSeq, accept)
        if (accept) {
            invalidateGroups()
        }
    }

    private suspend fun resolvePeer(peer: Peer): Peer = when (peer) {
        is Peer.Friend -> if (peer.uid.isNullOrEmpty()) {
            peer.copy(uid = getUidByUin(peer.uin))
        } else {
            peer
        }

        else -> peer
    }

    internal suspend fun emitEvent(event: BotEvent) {
        eventsMut.emit(event)
    }

    internal suspend fun onOnlineCompleted() {
        if (botConfig.faceRefreshInterval != null) {
            faceCatalog.warmUp()
        }
        if (botConfig.preloadContactsOnOnline) {
            try {
                val friends = getFriends(forceUpdate = true)
                val groups = getGroups(forceUpdate = true)
                val memberCount = groups.sumOf { it.getMembers(forceUpdate = true).size }
                logger.d {
                    "Preloaded ${friends.size} friends, ${groups.size} groups, and $memberCount group members"
                }
            } catch (e: Exception) {
                if (e is CancellationException) {
                    currentCoroutineContext().ensureActive()
                }
                logger.w(e) { "Failed to preload contacts on online" }
            }
        }
    }

    internal suspend fun resolveUin(uid: String): Long? {
        if (uid.isEmpty()) return null
        if (uid == client.session.uid && client.session.uin > 0L) {
            return client.session.uin
        }
        val resolver = client.config.identityResolver
        resolver.resolveUin(uid)?.takeIf { it > 0L }?.let { return it }
        if (resolver is AutoFetchIdentityResolver) {
            return null
        }
        return try {
            val info = client.contacts.fetchUserInfo(uid)
            info.uin.takeIf { it > 0L }
        } catch (e: Exception) {
            if (e is CancellationException) {
                currentCoroutineContext().ensureActive()
            }
            null
        }
    }

    internal fun getCachedFriend(uin: Long): BotFriend? = friendCache.getCached(uin)

    internal fun findCachedCategoryName(categoryId: Int): String? =
        friendCache.getAllCached()
            .firstOrNull { it.categoryId == categoryId && it.categoryName.isNotEmpty() }
            ?.categoryName

    internal fun getCachedGroup(uin: Long): BotGroup? = groupCache.getCached(uin)

    internal suspend fun invalidateFriend(uin: Long) {
        friendCache.invalidateKey(uin)
    }

    internal suspend fun invalidateFriends() {
        friendCache.invalidate()
    }

    internal suspend fun invalidateGroup(uin: Long) {
        groupCache.invalidateKey(uin)
    }

    internal suspend fun invalidateGroups() {
        groupCache.invalidate()
    }

    private suspend fun fetchFriendsInternal(): Map<Long, BotFriend> =
        client.contacts.fetchFriends().associate { friendInfo ->
            val existing = friendCache.getCached(friendInfo.uin)
            val entity = if (existing != null) {
                existing.updateInfo { friendInfo }
                existing
            } else {
                BotFriend(this, friendInfo)
            }
            friendInfo.uin to entity
        }

    private suspend fun fetchGroupsInternal(): Map<Long, BotGroup> =
        client.groups.fetchGroups().associate { groupInfo ->
            val existing = groupCache.getCached(groupInfo.uin)
            val entity = if (existing != null) {
                existing.updateInfo { groupInfo }
                existing
            } else {
                BotGroup(this, groupInfo)
            }
            groupInfo.uin to entity
        }
}
