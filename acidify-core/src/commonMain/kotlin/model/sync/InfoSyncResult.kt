package org.ntqqrev.acidify.model.sync

import org.ntqqrev.acidify.model.PinnedChats
import org.ntqqrev.acidify.model.dataline.DatalineMessage

/**
 * Aggregated result of an `SsoInfoSync` + `InfoSyncPush` / `PushParams` sync cycle.
 */
public data class InfoSyncResult(
    public val cursor: SyncCursor,
    public val groupNodes: List<SyncGroupNode> = emptyList(),
    public val groupMessages: List<SyncGroupMessages> = emptyList(),
    public val friendSessions: List<SyncFriendSession> = emptyList(),
    public val datalineMessages: List<DatalineMessage> = emptyList(),
    public val pinnedChats: PinnedChats? = null,
    public val onlineDevices: List<OnlineDevice> = emptyList(),
    public val suggestSyncInterval: Int = 0,
    public val groupReplenishLimit: Int = 0,
    public val friendListSmallSeq: Int = 0,
    public val friendListBigSeq: Int = 0,
    public val groupMsgStorageTime: Long = 0L,
)
