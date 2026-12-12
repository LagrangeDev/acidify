package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.model.sync.InfoSyncResult
import org.ntqqrev.acidify.model.sync.SyncCursor

public class SyncApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    public suspend fun syncInfo(
        cursor: SyncCursor = SyncCursor(),
        includePinned: Boolean = true,
        includeOnlineDevices: Boolean = true,
        timeoutMillis: Long = 15_000L,
    ): InfoSyncResult = TODO("RegisterProxy.SsoInfoSync")
}
