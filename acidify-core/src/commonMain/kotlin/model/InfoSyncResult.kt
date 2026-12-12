package org.ntqqrev.acidify.model

public data class InfoSyncResult(
    public val cursor: SyncCursor,
    public val suggestSyncInterval: Long = 0L,
)
