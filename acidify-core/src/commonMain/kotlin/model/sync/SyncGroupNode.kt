package org.ntqqrev.acidify.model.sync

import org.ntqqrev.acidify.model.GroupMsgMask

/**
 * Group conversation node state pushed by `InfoSyncPush`.
 */
public data class SyncGroupNode(
    public val groupUin: Long,
    public val groupName: String,
    public val lastMsgSeq: Long,
    public val totalSeq: Long,
    public val lastMsgTime: Long,
    public val readSeq: Long,
    public val msgMask: GroupMsgMask,
    public val allMsgExpired: Boolean,
    public val noFurtherMsgs: Boolean,
    public val serviceMaxEventSeq: Long,
    public val needCheckSeqOnOpen: Boolean,
)
