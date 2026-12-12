package org.ntqqrev.acidify.js.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.AcidifyClient
import kotlin.js.JsExport
import kotlin.js.JsName
import kotlin.js.Promise

@JsExport
@JsName("AuthApi")
public open class JsAuthApi internal constructor(
    private val client: AcidifyClient<*>,
    internal val scope: CoroutineScope,
) {
    public fun online(): Promise<Unit> = scope.promise { client.auth.online() }
    public fun offline(): Promise<Unit> = scope.promise { client.auth.offline() }
}
