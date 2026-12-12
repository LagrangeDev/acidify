package org.ntqqrev.acidify.model.sync

import kotlinx.serialization.Serializable

/**
 * Inclusive sequence range for batch-pulling friend messages.
 */
@Serializable
public data class FriendSyncRange(
    public val friendUin: Long,
    public val beginSeq: Long,
    public val endSeq: Long,
)
