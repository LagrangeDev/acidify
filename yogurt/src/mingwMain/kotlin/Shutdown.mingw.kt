package org.ntqqrev.yogurt

import io.ktor.server.engine.*
import kotlinx.atomicfu.atomic
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.staticCFunction
import org.ntqqrev.yogurt.YogurtApp.t
import platform.windows.*

// Ctrl 事件回调运行在系统注入的独立线程上，可以安全执行停机 hook；
// 且 CTRL_CLOSE_EVENT 要求回调阻塞期间进程才存活，故必须在回调内完成停机。
// hook 用 atomic 保证主线程写、回调线程读的可见性；getAndSet 一次性消费，防止重复触发。
private val shutdownHook = atomic<(() -> Unit)?>(null)

@OptIn(ExperimentalForeignApi::class)
actual fun EmbeddedServer<*, *>.onSigint(hook: () -> Unit) {
    shutdownHook.value = hook
    SetConsoleCtrlHandler(
        staticCFunction { fdwCtrlType ->
            when (fdwCtrlType.toInt()) {
                CTRL_C_EVENT, CTRL_CLOSE_EVENT -> {
                    t.println("收到关闭信号，正在关闭...")
                    try {
                        shutdownHook.getAndSet(null)?.invoke()
                    } catch (_: Throwable) {
                    }
                    ExitProcess(0u)
                    TRUE
                }

                else -> FALSE
            }
        },
        TRUE,
    )
}

actual fun shutdownRequested(): Boolean = false

actual fun halt(status: Int) {
    ExitProcess(status.toUInt())
}
