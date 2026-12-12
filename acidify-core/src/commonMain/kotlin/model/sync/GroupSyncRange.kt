package org.ntqqrev.acidify.model.sync

import kotlinx.serialization.Serializable

/**
 * Inclusive sequence range for batch-pulling group messages.
 */
@Serializable
public data class GroupSyncRange(
    public val groupUin: Long,
    public val beginSeq: Long,
    public val endSeq: Long,
)
