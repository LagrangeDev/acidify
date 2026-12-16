@file:JvmName("Main")

package org.ntqqrev.yogurt

import com.github.ajalt.mordant.rendering.TextColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.ntqqrev.yogurt.YogurtApp.config
import org.ntqqrev.yogurt.YogurtApp.t
import org.ntqqrev.yogurt.util.SecretInspector
import org.ntqqrev.yogurt.util.isCausedByAddrInUse
import kotlin.jvm.JvmName
import kotlin.time.Duration.Companion.milliseconds

fun main(args: Array<String>) {
    if ("--show-secrets" in args || "-S" in args) {
        SecretInspector.printSecretsSummary(t, config, forceReveal = true)
        return
    }
    if ("--help" in args || "-h" in args) {
        t.println("用法: yogurt [选项]")
        t.println("  --show-secrets, -S   明文打印当前配置文件中的密码、Token 及本地会话状态后退出")
        t.println("  --help, -h           显示帮助信息")
        return
    }

    val server = YogurtApp.createServer()
    try {
        server.start(wait = false)
        server.onSigint {
            server.stop(gracePeriodMillis = 2000L, timeoutMillis = 5000L)
        }
        runBlocking {
            delay(Long.MAX_VALUE.milliseconds)
        }
    } catch (e: Throwable) {
        if (e.isCausedByAddrInUse()) {
            t.println(
                TextColors.red(
                    """
                    无法启动服务器，可能是 ${config.milky.http.host}:${config.milky.http.port} 已被占用。
                    请检查是否有其他程序正在使用该地址，或修改 ${Paths.config} 中的 milky.http.host / port 后重试。
                    """.trimIndent(),
                ),
            )
        }
        throw e
    }
}

