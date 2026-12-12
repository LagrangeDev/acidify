package org.ntqqrev.acidify.model.sync

import org.ntqqrev.acidify.model.message.IncomingMessage

/**
 * Batch of synced C2C messages for a single conversation (from `C2cMsgPush`).
 */
public data class SyncFriendMessages(
    public val peerUin: Long,
    public val peerUid: String,
    public val messages: List<IncomingMessage>,
)
