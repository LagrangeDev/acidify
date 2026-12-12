package org.ntqqrev.acidify.model.sync

import org.ntqqrev.acidify.model.message.IncomingMessage

/**
 * Batch of synced messages for a single group (from `InfoSyncPush` or `GroupMsgPush`).
 */
public data class SyncGroupMessages(
    public val groupUin: Long,
    public val beginSeq: Long,
    public val endSeq: Long,
    public val messages: List<IncomingMessage>,
)
