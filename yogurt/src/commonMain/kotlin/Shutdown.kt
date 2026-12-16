package org.ntqqrev.yogurt

import io.ktor.server.engine.*

expect fun EmbeddedServer<*, *>.onSigint(hook: () -> Unit)

/** 是否收到关闭信号。posix 由 main 轮询后在主线程执行停机；JVM/mingw 恒为 false（各自回调机制内处理）。 */
expect fun shutdownRequested(): Boolean

expect fun halt(status: Int)
