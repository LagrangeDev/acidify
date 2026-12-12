package org.ntqqrev.yogurt

import io.ktor.server.engine.*
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.staticCFunction
import org.ntqqrev.yogurt.YogurtApp.t
import platform.posix.SIGINT
import platform.posix._exit
import platform.posix.signal

@OptIn(ExperimentalForeignApi::class)
actual fun EmbeddedServer<*, *>.onSigint(hook: () -> Unit) {
    signal(
        SIGINT,
        staticCFunction { _ ->
            t.println("收到 SIGINT 信号，正在关闭...")
            _exit(0)
        },
    )
}

actual fun halt(status: Int) {
    _exit(status)
}
