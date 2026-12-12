package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.sync.FriendSyncRange
import org.ntqqrev.acidify.model.sync.GroupSyncRange
import org.ntqqrev.acidify.model.sync.InfoSyncResult
import org.ntqqrev.acidify.model.sync.OnlineDevice
import org.ntqqrev.acidify.model.sync.SyncCursor
import org.ntqqrev.acidify.model.sync.SyncFriendMessages
import org.ntqqrev.acidify.model.sync.SyncFriendSession
import org.ntqqrev.acidify.model.sync.SyncGroupMessages
import org.ntqqrev.acidify.model.sync.SyncGroupNode

@JsExport
@JsName("SyncCursorInput")
public external interface JsSyncCursorInput {
    public val c2cCookie: String?
    public val lastC2cCookie: String?
    public val c2cLastMsgTime: Long?
    public val groupLastMsgTime: Long?
}

@JsExport
@JsName("SyncCursor")
public class JsSyncCursor(
    public val c2cCookie: String? = null,
    public val lastC2cCookie: String? = null,
    public val c2cLastMsgTime: Long = 0L,
    public val groupLastMsgTime: Long = 0L,
)

@JsExport
@JsName("GroupSyncRange")
public external interface JsGroupSyncRange {
    public val groupUin: Long
    public val beginSeq: Long
    public val endSeq: Long
}

@JsExport
@JsName("FriendSyncRange")
public external interface JsFriendSyncRange {
    public val friendUin: Long
    public val beginSeq: Long
    public val endSeq: Long
}

@JsExport
@JsName("OnlineDevice")
public class JsOnlineDevice internal constructor(
    public val instanceId: Int,
    public val clientType: Int,
    public val newClientType: Int,
    public val platformId: Int,
    public val state: Int,
    public val lockStatus: Int,
    public val deviceName: String,
    public val subInfo: String,
)

@JsExport
@JsName("SyncGroupNode")
public class JsSyncGroupNode internal constructor(
    public val groupUin: Long,
    public val groupName: String,
    public val lastMsgSeq: Long,
    public val totalSeq: Long,
    public val lastMsgTime: Long,
    public val readSeq: Long,
    public val msgMask: String,
    public val allMsgExpired: Boolean,
    public val noFurtherMsgs: Boolean,
    public val serviceMaxEventSeq: Long,
    public val needCheckSeqOnOpen: Boolean,
)

@JsExport
@JsName("SyncGroupMessages")
public class JsSyncGroupMessages internal constructor(
    public val groupUin: Long,
    public val beginSeq: Long,
    public val endSeq: Long,
    public val messages: Array<JsIncomingMessage>,
)

@JsExport
@JsName("SyncFriendSession")
public class JsSyncFriendSession internal constructor(
    public val peerUin: Long,
    public val peerUid: String,
    public val lastMsgSeq: Long,
    public val lastMsgTime: Long,
    public val lastReadSeq: Long,
    public val lastReadTime: Long,
    public val isComplete: Boolean,
    public val c2cType: Int,
    public val serviceType: Int,
    public val messages: Array<JsIncomingMessage>,
)

@JsExport
@JsName("SyncFriendMessages")
public class JsSyncFriendMessages internal constructor(
    public val peerUin: Long,
    public val peerUid: String,
    public val messages: Array<JsIncomingMessage>,
)

@JsExport
@JsName("InfoSyncResult")
public class JsInfoSyncResult internal constructor(
    public val cursor: JsSyncCursor,
    public val groupNodes: Array<JsSyncGroupNode>,
    public val groupMessages: Array<JsSyncGroupMessages>,
    public val friendSessions: Array<JsSyncFriendSession>,
    public val pinnedChats: JsPinnedChats?,
    public val onlineDevices: Array<JsOnlineDevice>,
    public val suggestSyncInterval: Int,
    public val groupReplenishLimit: Int,
    public val friendListSmallSeq: Int,
    public val friendListBigSeq: Int,
    public val groupMsgStorageTime: Long,
)

internal fun JsSyncCursorInput?.toKotlin(): SyncCursor = if (this == null) {
    SyncCursor()
} else {
    SyncCursor(
        c2cCookie = c2cCookie,
        lastC2cCookie = lastC2cCookie,
        c2cLastMsgTime = c2cLastMsgTime ?: 0L,
        groupLastMsgTime = groupLastMsgTime ?: 0L,
    )
}

internal fun SyncCursor.toJs(): JsSyncCursor = JsSyncCursor(
    c2cCookie = c2cCookie,
    lastC2cCookie = lastC2cCookie,
    c2cLastMsgTime = c2cLastMsgTime,
    groupLastMsgTime = groupLastMsgTime,
)

internal fun JsGroupSyncRange.toKotlin(): GroupSyncRange = GroupSyncRange(
    groupUin = groupUin,
    beginSeq = beginSeq,
    endSeq = endSeq,
)

internal fun JsFriendSyncRange.toKotlin(): FriendSyncRange = FriendSyncRange(
    friendUin = friendUin,
    beginSeq = beginSeq,
    endSeq = endSeq,
)

internal fun OnlineDevice.toJs(): JsOnlineDevice = JsOnlineDevice(
    instanceId = instanceId,
    clientType = clientType,
    newClientType = newClientType,
    platformId = platformId,
    state = state,
    lockStatus = lockStatus,
    deviceName = deviceName,
    subInfo = subInfo,
)

internal fun SyncGroupNode.toJs(): JsSyncGroupNode = JsSyncGroupNode(
    groupUin = groupUin,
    groupName = groupName,
    lastMsgSeq = lastMsgSeq,
    totalSeq = totalSeq,
    lastMsgTime = lastMsgTime,
    readSeq = readSeq,
    msgMask = msgMask.toJs(),
    allMsgExpired = allMsgExpired,
    noFurtherMsgs = noFurtherMsgs,
    serviceMaxEventSeq = serviceMaxEventSeq,
    needCheckSeqOnOpen = needCheckSeqOnOpen,
)

internal fun SyncGroupMessages.toJs(): JsSyncGroupMessages = JsSyncGroupMessages(
    groupUin = groupUin,
    beginSeq = beginSeq,
    endSeq = endSeq,
    messages = messages.map { it.toJs() }.toTypedArray(),
)

internal fun SyncFriendSession.toJs(): JsSyncFriendSession = JsSyncFriendSession(
    peerUin = peerUin,
    peerUid = peerUid,
    lastMsgSeq = lastMsgSeq,
    lastMsgTime = lastMsgTime,
    lastReadSeq = lastReadSeq,
    lastReadTime = lastReadTime,
    isComplete = isComplete,
    c2cType = c2cType,
    serviceType = serviceType,
    messages = messages.map { it.toJs() }.toTypedArray(),
)

internal fun SyncFriendMessages.toJs(): JsSyncFriendMessages = JsSyncFriendMessages(
    peerUin = peerUin,
    peerUid = peerUid,
    messages = messages.map { it.toJs() }.toTypedArray(),
)

internal fun InfoSyncResult.toJs(): JsInfoSyncResult = JsInfoSyncResult(
    cursor = cursor.toJs(),
    groupNodes = groupNodes.map { it.toJs() }.toTypedArray(),
    groupMessages = groupMessages.map { it.toJs() }.toTypedArray(),
    friendSessions = friendSessions.map { it.toJs() }.toTypedArray(),
    pinnedChats = pinnedChats?.toJs(),
    onlineDevices = onlineDevices.map { it.toJs() }.toTypedArray(),
    suggestSyncInterval = suggestSyncInterval,
    groupReplenishLimit = groupReplenishLimit,
    friendListSmallSeq = friendListSmallSeq,
    friendListBigSeq = friendListBigSeq,
    groupMsgStorageTime = groupMsgStorageTime,
)
