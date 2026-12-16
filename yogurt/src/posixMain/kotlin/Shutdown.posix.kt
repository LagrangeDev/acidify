package org.ntqqrev.yogurt

import io.ktor.server.engine.*
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.staticCFunction
import platform.posix.SIGINT
import platform.posix.SIGTERM
import platform.posix._exit
import platform.posix.signal
import kotlin.concurrent.Volatile

// 信号处理器内只做置位（println/stop 均非 async-signal-safe）；
// 停机 hook 由 main 轮询 shutdownRequested() 后在主线程执行。
@Volatile
private var sigintReceived = false

@OptIn(ExperimentalForeignApi::class)
actual fun EmbeddedServer<*, *>.onSigint(hook: () -> Unit) {
    // docker stop / 编排系统默认发送 SIGTERM，与 SIGINT 走同一置位流程触发优雅停机。
    val handler = staticCFunction<Int, Unit> { _ ->
        sigintReceived = true
    }
    signal(SIGINT, handler)
    signal(SIGTERM, handler)
}

actual fun shutdownRequested(): Boolean = sigintReceived

actual fun halt(status: Int) {
    _exit(status)
}
