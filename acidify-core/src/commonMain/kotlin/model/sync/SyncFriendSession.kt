package org.ntqqrev.acidify.model.sync

import org.ntqqrev.acidify.model.message.IncomingMessage

/**
 * Friend or temporary chat session node and initial message batch pushed by `InfoSyncPush`.
 */
public data class SyncFriendSession(
    public val peerUin: Long,
    public val peerUid: String,
    public val lastMsgSeq: Long,
    public val lastMsgTime: Long,
    public val lastReadSeq: Long,
    public val lastReadTime: Long,
    public val isComplete: Boolean,
    public val c2cType: Int,
    public val serviceType: Int,
    public val messages: List<IncomingMessage>,
)
