package org.ntqqrev.acidify.model.sync

import kotlinx.serialization.Serializable

/**
 * RegisterProxy incremental sync cursor persisted by the caller and passed back to `syncInfo`.
 */
@Serializable
public data class SyncCursor(
    public val c2cCookie: String? = null,
    public val lastC2cCookie: String? = null,
    public val c2cLastMsgTime: Long = 0L,
    public val groupLastMsgTime: Long = 0L,
)
