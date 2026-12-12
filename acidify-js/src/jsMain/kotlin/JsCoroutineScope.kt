package org.ntqqrev.acidify.js

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlin.js.JsExport
import kotlin.js.JsName

@JsExport
@JsName("CoroutineScope")
public class JsCoroutineScope(
    supervisor: Boolean = true,
) {
    internal val value: CoroutineScope = CoroutineScope(if (supervisor) SupervisorJob() else Job())

    public fun cancel() {
        value.cancel()
    }
}
