package org.ntqqrev.acidify.js.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.PcClient
import kotlin.js.JsExport
import kotlin.js.JsName
import kotlin.js.Promise

@JsExport
@JsName("PcAuthApi")
public class JsPcAuthApi internal constructor(
    private val pcClient: PcClient,
    scope: CoroutineScope,
) : JsAuthApi(pcClient, scope) {
    public fun renewTickets(): Promise<String> = scope.promise {
        pcClient.auth.renewTickets().toString()
    }
}
