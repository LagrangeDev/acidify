package org.ntqqrev.acidify.js.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.js.model.JsFriendSyncRange
import org.ntqqrev.acidify.js.model.JsGroupSyncRange
import org.ntqqrev.acidify.js.model.JsInfoSyncResult
import org.ntqqrev.acidify.js.model.JsSyncCursorInput
import org.ntqqrev.acidify.js.model.JsSyncFriendMessages
import org.ntqqrev.acidify.js.model.JsSyncGroupMessages
import org.ntqqrev.acidify.js.model.toJs
import org.ntqqrev.acidify.js.model.toKotlin
import kotlin.js.Promise

@JsExport
@JsName("SyncApi")
public class JsSyncApi internal constructor(
    private val client: AcidifyClient<*>,
    private val scope: CoroutineScope,
) {
    public fun syncInfo(
        cursor: JsSyncCursorInput? = null,
        includePinned: Boolean = true,
        includeOnlineDevices: Boolean = true,
        timeoutMillis: Long = 15_000L,
    ): Promise<JsInfoSyncResult> = scope.promise {
        client.sync.syncInfo(
            cursor = cursor.toKotlin(),
            includePinned = includePinned,
            includeOnlineDevices = includeOnlineDevices,
            timeoutMillis = timeoutMillis,
        ).toJs()
    }

    public fun batchSyncGroupMessages(
        ranges: Array<JsGroupSyncRange>,
        timeoutMillis: Long = 15_000L,
    ): Promise<Array<JsSyncGroupMessages>> = scope.promise {
        client.sync.batchSyncGroupMessages(
            ranges = ranges.map { it.toKotlin() },
            timeoutMillis = timeoutMillis,
        ).map { it.toJs() }.toTypedArray()
    }

    public fun batchSyncFriendMessages(
        ranges: Array<JsFriendSyncRange>,
        timeoutMillis: Long = 15_000L,
    ): Promise<Array<JsSyncFriendMessages>> = scope.promise {
        client.sync.batchSyncFriendMessages(
            ranges = ranges.map { it.toKotlin() },
            timeoutMillis = timeoutMillis,
        ).map { it.toJs() }.toTypedArray()
    }
}
