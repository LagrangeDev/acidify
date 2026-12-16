package org.ntqqrev.yogurt

import io.ktor.server.engine.*

actual fun EmbeddedServer<*, *>.onSigint(hook: () -> Unit) {
    addShutdownHook(hook)
}

actual fun shutdownRequested(): Boolean = false

actual fun halt(status: Int) {
    Runtime.getRuntime().halt(status)
}
