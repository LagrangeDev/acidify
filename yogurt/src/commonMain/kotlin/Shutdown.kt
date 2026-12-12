package org.ntqqrev.yogurt

import io.ktor.server.engine.*

expect fun EmbeddedServer<*, *>.onSigint(hook: () -> Unit)

expect fun halt(status: Int)
