package org.ntqqrev.acidify.api

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.message.DatalineParser
import org.ntqqrev.acidify.internal.message.MessageParser
import org.ntqqrev.acidify.internal.proto.message.action.SsoBatchGetC2cMsgReq
import org.ntqqrev.acidify.internal.proto.message.action.SsoSyncGroupMsgReq
import org.ntqqrev.acidify.internal.proto.system.InfoSyncPush
import org.ntqqrev.acidify.internal.service.friend.FetchFriends
import org.ntqqrev.acidify.internal.service.message.BatchSyncFriendMessages
import org.ntqqrev.acidify.internal.service.message.BatchSyncGroupMessages
import org.ntqqrev.acidify.internal.service.system.FetchUserInfo
import org.ntqqrev.acidify.internal.service.system.SendInfoSync
import org.ntqqrev.acidify.model.GroupMsgMask
import org.ntqqrev.acidify.model.PinnedChats
import org.ntqqrev.acidify.model.dataline.DatalineMessage
import org.ntqqrev.acidify.model.message.IncomingMessage
import org.ntqqrev.acidify.model.sync.FriendSyncRange
import org.ntqqrev.acidify.model.sync.GroupSyncRange
import org.ntqqrev.acidify.model.sync.InfoSyncResult
import org.ntqqrev.acidify.model.sync.OnlineDevice
import org.ntqqrev.acidify.model.sync.SyncCursor
import org.ntqqrev.acidify.model.sync.SyncFriendMessages
import org.ntqqrev.acidify.model.sync.SyncFriendSession
import org.ntqqrev.acidify.model.sync.SyncGroupMessages
import org.ntqqrev.acidify.model.sync.SyncGroupNode
import kotlin.random.Random

private const val SYNC_FLAG_PUSH_PARAMS = 0x001L
private const val SYNC_FLAG_GROUP_NODES = 0x002L
private const val SYNC_FLAG_GROUP_MSGS = 0x004L
private const val SYNC_FLAG_C2C_MSGS = 0x008L
private const val SYNC_FLAG_FRIEND_SEQ_AND_BUSI = 0x080L
private const val SYNC_FLAG_TOP_INFOS = 0x200L
private const val SYNC_FLAG_FIRST_VIEW_EXT = 0x400L

/**
 * RegisterProxy state synchronization and batch offline message catch-up operations.
 */
public class SyncApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    /**
     * Executes a RegisterProxy info and offline message sync cycle (`SsoInfoSync` + aggregated
     * `InfoSyncPush` / `PushParams` fragments).
     *
     * Synced messages are returned directly without emitting into [AcidifyClient.events]; callers
     * should persist the returned [InfoSyncResult.cursor] for subsequent incremental syncs.
     *
     * @param cursor Incremental cursor from the previous sync; pass default [SyncCursor] on cold start.
     * @param includePinned Whether to request pinned chat metadata (`InfoSyncPush` field 12).
     * @param includeOnlineDevices Whether to request online devices and retention settings (`PushParams`).
     * @param timeoutMillis Maximum time in milliseconds to wait for server push fragment aggregation.
     */
    public suspend fun syncInfo(
        cursor: SyncCursor = SyncCursor(),
        includePinned: Boolean = true,
        includeOnlineDevices: Boolean = true,
        timeoutMillis: Long = 15_000L,
    ): InfoSyncResult = client.infoSync.infoSyncMutex.withLock {
        var syncFlag = SYNC_FLAG_GROUP_NODES or
            SYNC_FLAG_GROUP_MSGS or
            SYNC_FLAG_C2C_MSGS or
            SYNC_FLAG_FRIEND_SEQ_AND_BUSI or
            SYNC_FLAG_FIRST_VIEW_EXT
        if (includeOnlineDevices) syncFlag = syncFlag or SYNC_FLAG_PUSH_PARAMS
        if (includePinned) syncFlag = syncFlag or SYNC_FLAG_TOP_INFOS

        val reqRandom = Random.nextInt(1, Int.MAX_VALUE)
        val c2cCookieBytes = cursor.c2cCookie
            ?.takeIf { it.isNotEmpty() }
            ?.hexToByteArray()
            ?: ByteArray(0)
        val lastC2cCookieBytes = cursor.lastC2cCookie
            ?.takeIf { it.isNotEmpty() }
            ?.hexToByteArray()
            ?: ByteArray(0)

        val pending = client.infoSync.registerInfoSync(reqRandom)
        try {
            val resp = client.callService(
                SendInfoSync,
                SendInfoSync.Req(
                    syncFlag = syncFlag,
                    reqRandom = reqRandom,
                    groupLastMsgTime = cursor.groupLastMsgTime,
                    c2cMsgCookie = c2cCookieBytes,
                    c2cLastMsgTime = cursor.c2cLastMsgTime,
                    lastC2cMsgCookie = lastC2cCookieBytes,
                    syncScene = 1L,
                ),
            )

            val acc = withTimeout(timeoutMillis) {
                pending.done.await()
            }

            // Record all discovered C2C (uin, uid) pairs before resolving pinned uids
            client.config.identityResolver.recordAll(
                acc.c2cUinPairs.mapNotNull { pair ->
                    if (pair.peerUin > 0L && pair.peerUid.isNotEmpty()) {
                        pair.peerUin to pair.peerUid
                    } else {
                        null
                    }
                },
            )

            // Deduplicate group nodes, keeping the latest node received for each group
            val groupNodeMap = linkedMapOf<Long, SyncGroupNode>()
            acc.groupNodes.forEach { node ->
                if (node.groupCode > 0L) {
                    groupNodeMap[node.groupCode] = SyncGroupNode(
                        groupUin = node.groupCode,
                        groupName = node.groupName,
                        lastMsgSeq = node.msgSeq,
                        totalSeq = node.totalSeq,
                        lastMsgTime = node.msgTime,
                        readSeq = node.readSeq,
                        msgMask = GroupMsgMask.from(node.mask.toInt()),
                        allMsgExpired = node.allMsgExpired,
                        noFurtherMsgs = node.noFurtherMsgs,
                        serviceMaxEventSeq = node.serviceMaxEventSeq,
                        needCheckSeqOnOpen = node.needCheckSeqOnAioOpen,
                    )
                }
            }
            val groupNodes = groupNodeMap.values.toList()

            // Merge first-view group messages across fragments
            val groupMessages = mergeGroupMsgItems(acc.groupMsgItems)

            // Cache online devices early so offline Dataline messages can resolve instId -> clientType
            val onlineDevices = acc.onlineDevices.map { dev ->
                OnlineDevice(
                    instanceId = dev.instanceId,
                    clientType = dev.clientType,
                    newClientType = dev.newClientType,
                    platformId = dev.platformId,
                    state = dev.state,
                    lockStatus = dev.lockStatus,
                    deviceName = dev.deviceName,
                    subInfo = dev.subInfo,
                )
            }
            if (onlineDevices.isNotEmpty()) {
                client.dataline.updateOnlineDevices(onlineDevices)
            }

            // Merge C2C sessions and messages (splitting out 0x211_0x7 Dataline messages)
            val friendSessionMap = linkedMapOf<String, MutableFriendSession>()
            val rawDatalineMessages = mutableListOf<DatalineMessage>()
            acc.c2cUinPairs.forEach { pair ->
                val key = pair.peerUid.ifEmpty { pair.peerUin.toString() }
                val parsed = mutableListOf<IncomingMessage>()
                for (rawMsg in pair.messages) {
                    if (DatalineParser.isDatalineMessage(rawMsg)) {
                        DatalineParser.parse(client, rawMsg)?.let { rawDatalineMessages += it }
                    } else {
                        MessageParser.parseIncoming(client, rawMsg)?.let { parsed += it }
                    }
                }
                val existing = friendSessionMap[key]
                if (existing == null) {
                    friendSessionMap[key] = MutableFriendSession(
                        peerUin = pair.peerUin,
                        peerUid = pair.peerUid,
                        lastMsgSeq = pair.lastMsgSeq,
                        lastMsgTime = pair.lastMsgTime,
                        lastReadSeq = pair.lastReadSeq,
                        lastReadTime = pair.lastReadTime,
                        isComplete = pair.isComplete != 0,
                        c2cType = pair.c2cType,
                        serviceType = pair.serviceType,
                        messages = parsed,
                    )
                } else {
                    if (existing.peerUin == 0L && pair.peerUin > 0L) existing.peerUin = pair.peerUin
                    if (existing.peerUid.isEmpty() && pair.peerUid.isNotEmpty()) existing.peerUid = pair.peerUid
                    existing.lastMsgSeq = maxOf(existing.lastMsgSeq, pair.lastMsgSeq)
                    existing.lastMsgTime = maxOf(existing.lastMsgTime, pair.lastMsgTime)
                    existing.lastReadSeq = maxOf(existing.lastReadSeq, pair.lastReadSeq)
                    existing.lastReadTime = maxOf(existing.lastReadTime, pair.lastReadTime)
                    existing.isComplete = existing.isComplete && (pair.isComplete != 0)
                    existing.messages += parsed
                }
            }
            val datalineMessages = rawDatalineMessages
                .distinctBy { msg ->
                    if (msg.sequence != 0L) {
                        Triple(msg.sequence, msg.subCmd, msg.sessionId)
                    } else {
                        msg
                    }
                }
                .sortedWith(compareBy<DatalineMessage> { it.timestamp }.thenBy { it.sequence })
            val friendSessions = friendSessionMap.values.map { session ->
                val deduped = session.messages
                    .distinctBy { it.sequence }
                    .sortedBy { it.sequence }
                val resolvedUin = if (session.peerUin > 0L) {
                    session.peerUin
                } else {
                    deduped.firstOrNull()?.peerUin ?: 0L
                }
                SyncFriendSession(
                    peerUin = resolvedUin,
                    peerUid = session.peerUid,
                    lastMsgSeq = session.lastMsgSeq,
                    lastMsgTime = session.lastMsgTime,
                    lastReadSeq = session.lastReadSeq,
                    lastReadTime = session.lastReadTime,
                    isComplete = session.isComplete,
                    c2cType = session.c2cType,
                    serviceType = session.serviceType,
                    messages = deduped,
                )
            }

            // Resolve pinned chats without failing the whole sync if a single uid cannot be resolved
            val pinnedChats = acc.topInfos?.let { top ->
                val friendUins = coroutineScope {
                    top.friends
                        .map { it.uid }
                        .filter { it.isNotEmpty() }
                        .map { uid -> async { resolveUinByUidOrNull(uid) } }
                        .awaitAll()
                        .filterNotNull()
                }
                val groupUins = top.groups.map { it.groupUin }.filter { it > 0L }
                PinnedChats(
                    friendUins = friendUins,
                    groupUins = groupUins,
                )
            }

            val nextC2cLastMsgTime = maxOf(
                cursor.c2cLastMsgTime,
                friendSessions.maxOfOrNull { it.lastMsgTime } ?: 0L,
                friendSessions.flatMap { it.messages }.maxOfOrNull { it.timestamp } ?: 0L,
                datalineMessages.maxOfOrNull { it.timestamp } ?: 0L,
            )
            val nextGroupLastMsgTime = maxOf(
                cursor.groupLastMsgTime,
                groupNodes.maxOfOrNull { it.lastMsgTime } ?: 0L,
                groupMessages.flatMap { it.messages }.maxOfOrNull { it.timestamp } ?: 0L,
            )
            val nextCursor = SyncCursor(
                c2cCookie = acc.c2cMsgCookie?.toHexString() ?: cursor.c2cCookie,
                lastC2cCookie = acc.lastC2cMsgCookie?.toHexString() ?: cursor.lastC2cCookie,
                c2cLastMsgTime = nextC2cLastMsgTime,
                groupLastMsgTime = nextGroupLastMsgTime,
            )

            InfoSyncResult(
                cursor = nextCursor,
                groupNodes = groupNodes,
                groupMessages = groupMessages,
                friendSessions = friendSessions,
                datalineMessages = datalineMessages,
                pinnedChats = pinnedChats,
                onlineDevices = onlineDevices,
                suggestSyncInterval = resp.syncInterval,
                groupReplenishLimit = resp.groupReplenishNum,
                friendListSmallSeq = resp.friendListSmallSeq,
                friendListBigSeq = resp.friendListBigSeq,
                groupMsgStorageTime = acc.groupMsgStorageTime,
            )
        } finally {
            client.infoSync.unregisterInfoSync(pending)
        }
    }

    /**
     * Batch-pulls group messages across inclusive sequence [ranges] (`SsoSyncGroupMsg` +
     * aggregated `GroupMsgPush`).
     */
    public suspend fun batchSyncGroupMessages(
        ranges: List<GroupSyncRange>,
        timeoutMillis: Long = 15_000L,
    ): List<SyncGroupMessages> {
        if (ranges.isEmpty()) return emptyList()
        val reqRandom = Random.nextInt(1, Int.MAX_VALUE)
        val pending = client.infoSync.registerGroupSync(reqRandom)
        try {
            val _ = client.callService(
                BatchSyncGroupMessages,
                BatchSyncGroupMessages.Req(
                    items = ranges.map {
                        SsoSyncGroupMsgReq.Item(
                            groupCode = it.groupUin,
                            beginSeq = it.beginSeq,
                            endSeq = it.endSeq,
                        )
                    },
                    reqRandom = reqRandom,
                ),
            )
            val rawItems = withTimeout(timeoutMillis) {
                pending.done.await()
            }
            return mergeGroupMsgItems(rawItems)
        } finally {
            client.infoSync.unregisterGroupSync(pending)
        }
    }

    /**
     * Batch-pulls private C2C messages across inclusive sequence [ranges] (`SsoBatchGetC2cMsg` +
     * aggregated `C2cMsgPush`).
     */
    public suspend fun batchSyncFriendMessages(
        ranges: List<FriendSyncRange>,
        timeoutMillis: Long = 15_000L,
    ): List<SyncFriendMessages> {
        if (ranges.isEmpty()) return emptyList()
        val resolvedItems = ranges.map { range ->
            val uid = resolveFriendUid(range.friendUin)
            range.friendUin to SsoBatchGetC2cMsgReq.Item(
                peerUid = uid,
                beginSeq = range.beginSeq,
                endSeq = range.endSeq,
            )
        }
        val uidToRequestedUin = resolvedItems.associate { (uin, item) -> item.peerUid to uin }

        val reqRandom = Random.nextInt(1, Int.MAX_VALUE)
        val pending = client.infoSync.registerC2cSync(reqRandom)
        try {
            val _ = client.callService(
                BatchSyncFriendMessages,
                BatchSyncFriendMessages.Req(
                    items = resolvedItems.map { it.second },
                    reqRandom = reqRandom,
                ),
            )
            val rawItems = withTimeout(timeoutMillis) {
                pending.done.await()
            }
            val grouped = linkedMapOf<String, MutableList<IncomingMessage>>()
            rawItems.forEach { item ->
                val parsed = item.messages.mapNotNull { MessageParser.parseIncoming(client, it) }
                val key = item.peerUid.ifEmpty { parsed.firstOrNull()?.peerUid.orEmpty() }
                if (key.isNotEmpty()) {
                    grouped.getOrPut(key) { mutableListOf() } += parsed
                }
            }
            return grouped.map { (peerUid, msgs) ->
                val deduped = msgs.distinctBy { it.sequence }.sortedBy { it.sequence }
                val peerUin = uidToRequestedUin[peerUid]
                    ?: deduped.firstOrNull()?.peerUin?.takeIf { it > 0L }
                    ?: resolveUinByUidOrNull(peerUid)
                    ?: 0L
                SyncFriendMessages(
                    peerUin = peerUin,
                    peerUid = peerUid,
                    messages = deduped,
                )
            }
        } finally {
            client.infoSync.unregisterC2cSync(pending)
        }
    }

    private suspend fun mergeGroupMsgItems(
        rawItems: List<InfoSyncPush.GroupMsgItem>,
    ): List<SyncGroupMessages> {
        val grouped = linkedMapOf<Long, MutableGroupBatch>()
        rawItems.forEach { item ->
            if (item.groupCode <= 0L) return@forEach
            val parsed = item.messages.mapNotNull { MessageParser.parseIncoming(client, it) }
            val existing = grouped[item.groupCode]
            if (existing == null) {
                grouped[item.groupCode] = MutableGroupBatch(
                    groupUin = item.groupCode,
                    beginSeq = item.beginSeq,
                    endSeq = item.endSeq,
                    messages = parsed.toMutableList(),
                )
            } else {
                if (item.beginSeq > 0L && (existing.beginSeq == 0L || item.beginSeq < existing.beginSeq)) {
                    existing.beginSeq = item.beginSeq
                }
                existing.endSeq = maxOf(existing.endSeq, item.endSeq)
                existing.messages += parsed
            }
        }
        return grouped.values.map { batch ->
            SyncGroupMessages(
                groupUin = batch.groupUin,
                beginSeq = batch.beginSeq,
                endSeq = batch.endSeq,
                messages = batch.messages.distinctBy { it.sequence }.sortedBy { it.sequence },
            )
        }
    }

    private suspend fun resolveUinByUidOrNull(uid: String): Long? {
        if (uid.isEmpty()) return null
        if (uid == client.session.uid && client.session.uin > 0L) {
            return client.session.uin
        }
        client.config.identityResolver.resolveUin(uid)?.let { return it }
        return try {
            val userInfo = client.callService(FetchUserInfo.ByUid, uid)
            if (userInfo.uin > 0L) {
                client.config.identityResolver.record(userInfo.uin, uid)
                userInfo.uin
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun resolveFriendUid(friendUin: Long): String {
        if (client.session.uin == friendUin && client.session.uid.isNotEmpty()) {
            return client.session.uid
        }
        client.config.identityResolver.resolveUid(friendUin)?.let { return it }

        var nextUin: Long? = null
        do {
            val resp = client.callService(FetchFriends, FetchFriends.Req(nextUin))
            nextUin = resp.nextUin
            client.config.identityResolver.recordAll(resp.friendDataList.map { it.uin to it.uid })
            val matched = resp.friendDataList.firstOrNull { it.uin == friendUin }?.uid
            if (!matched.isNullOrEmpty()) {
                return matched
            }
        } while (nextUin != null)

        return client.config.identityResolver.resolveUid(friendUin)
            ?: throw NoSuchElementException("Unable to resolve uid for friend uin $friendUin")
    }
}

private class MutableGroupBatch(
    val groupUin: Long,
    var beginSeq: Long,
    var endSeq: Long,
    val messages: MutableList<IncomingMessage>,
)

private class MutableFriendSession(
    var peerUin: Long,
    var peerUid: String,
    var lastMsgSeq: Long,
    var lastMsgTime: Long,
    var lastReadSeq: Long,
    var lastReadTime: Long,
    var isComplete: Boolean,
    val c2cType: Int,
    val serviceType: Int,
    val messages: MutableList<IncomingMessage>,
)
