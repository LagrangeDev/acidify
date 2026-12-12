package org.ntqqrev.yogurt

import com.github.ajalt.mordant.rendering.TextColors
import com.github.ajalt.mordant.terminal.Terminal
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.cio.*
import io.ktor.server.engine.*
import io.ktor.server.plugins.contentnegotiation.*
import kotlinx.coroutines.launch
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import org.ntqqrev.ktfs.withFs
import org.ntqqrev.yogurt.config.YogurtConfig
import org.ntqqrev.yogurt.util.configureEventLogging
import org.ntqqrev.yogurt.util.configureSessionStoreAutoSave

object YogurtApp {
    val config: YogurtConfig = YogurtConfig.loadOrCreate()
    val t: Terminal = Terminal(ansiLevel = config.logging.ansiLevel)

    fun createServer(): EmbeddedServer<CIOApplicationEngine, CIOApplicationEngine.Configuration> =
        embeddedServer(
            factory = CIO,
            port = config.milky.http.port,
            host = config.milky.http.host,
        ) {
            if (config.protocol.signApiUrl.isBlank()) {
                t.println(
                    TextColors.brightRed(
                        """
                        错误：未配置 protocol.signApiUrl，Yogurt 无法启动。
                        请编辑 ${Paths.config} 填入签名服务地址后重试。
                        """.trimIndent(),
                    ),
                )
                halt(1)
            }

            t.println(
                """
                .--------------------------------------.
                |   __  __                       __    |
                |   \ \/ /___  ____ ___  _______/ /_   |
                |    \  / __ \/ __ `/ / / / ___/ __/   |
                |    / / /_/ / /_/ / /_/ / /  / /_     |
                |   /_/\____/\__, /\__,_/_/   \__/     |
                |           /____/   Acidify v2        |
                '--------------------------------------'
                Listen Address: ${config.milky.http.host}:${config.milky.http.port}${config.milky.http.prefix}
                Data Directory: ${withFs { Path(".").absolute }}
                """.trimIndent(),
            )

            initializeBot()

            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }

            // Extension point: future Milky / debug / scripting modules plug in here.

            monitor.subscribe(ApplicationStarted) {
                configureSessionStoreAutoSave()
                configureEventLogging()

                launch {
                    runBotLogin()
                }
            }
        }
}
