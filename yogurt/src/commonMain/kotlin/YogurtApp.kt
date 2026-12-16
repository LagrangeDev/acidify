package org.ntqqrev.yogurt

import com.github.ajalt.mordant.rendering.TextColors
import com.github.ajalt.mordant.terminal.Terminal
import io.ktor.http.*
import io.ktor.serialization.kotlinx.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.cio.*
import io.ktor.server.engine.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.routing.*
import io.ktor.server.sse.*
import io.ktor.server.websocket.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.io.IOException
import kotlinx.io.files.Path
import org.ntqqrev.acidify.exception.OnlineException
import org.ntqqrev.acidify.exception.ServiceException
import org.ntqqrev.acidify.exception.UrlSignException
import org.ntqqrev.acidify.milky.MilkyContext
import org.ntqqrev.acidify.milky.configureMilky
import org.ntqqrev.ktfs.withFs
import org.ntqqrev.milky.milkyJsonModule
import org.ntqqrev.milky.milkyPackageVersion
import org.ntqqrev.milky.milkyVersion
import org.ntqqrev.yogurt.config.YogurtConfig
import org.ntqqrev.yogurt.debug.configureDebugFaceDetailsApi
import org.ntqqrev.yogurt.util.*
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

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
                Milky Version:  $milkyVersion ($milkyPackageVersion)
                Listen Address: ${config.milky.http.host}:${config.milky.http.port}${config.milky.http.prefix}
                Data Directory: ${withFs { Path(".").absolute }}
                """.trimIndent(),
            )

            SecretInspector.printSecretsSummary(t, config)

            if (
                !config.security.skipOnLaunchListenAddressCheck &&
                (config.milky.http.host == "0.0.0.0" || config.milky.http.host == "::") &&
                config.milky.http.accessToken.isEmpty()
            ) {
                t.println(
                    TextColors.brightYellow(
                        """
                        警告：当前监听 ${config.milky.http.host} 且未设置 milky.http.accessToken！
                        为防止远程伪造 Host 劫持 Bot，未配置 accessToken 时将严格仅放行本机回环 IP (127.0.0.1 / ::1)。
                        若你在 Docker 容器内跨容器或通过宿主机端口映射连接，请务必在 ${Paths.config} 中设置 milky.http.accessToken。
                        """.trimIndent(),
                    ),
                )
                if (!isDockerEnv) {
                    t.println(TextColors.brightYellow("程序将在 10 秒后继续运行..."))
                    delay(10_000.milliseconds)
                }
            }

            withFs { Paths.media.createDirectories() }

            val bot = initializeBot()

            install(ContentNegotiation) {
                json(milkyJsonModule)
            }
            install(WebSockets) {
                contentConverter = KotlinxWebsocketSerializationConverter(milkyJsonModule)
            }
            install(SSE)
            install(CORS) {
                if (config.milky.http.corsOrigins.isEmpty()) {
                    anyHost()
                } else {
                    config.milky.http.corsOrigins.forEach { allowHost(it) }
                }
                allowHeader(HttpHeaders.ContentType)
                allowHeader(HttpHeaders.Authorization)
            }

            val ctx = MilkyContext(
                application = this@embeddedServer,
                implName = "Yogurt",
                implVersion = "0.2.0",
                protocolOs = config.protocol.os,
                httpAccessToken = config.milky.http.accessToken,
                webhookEndpoints = config.milky.webhook.endpoints.map { endpoint ->
                    MilkyContext.WebhookEndpoint(endpoint.url, endpoint.accessToken)
                },
                reportSelfMessage = config.milky.reportSelfMessage,
                uriResolver = ::resolveUri,
                codec = FFmpegCodec,
                httpHost = config.milky.http.host,
                allowEventQueryToken = config.milky.http.allowEventQueryToken,
                initialBot = bot,
            )

            context(ctx) {
                val rawPrefix = config.milky.http.prefix.ifEmpty { "/" }
                val prefix = if (rawPrefix == "/") "/" else rawPrefix.removeSuffix("/")

                routing {
                    route(prefix) {
                        configureMilky()

                        if (config.debug.enableFaceDetailsApi) {
                            route("/debug") {
                                configureDebugFaceDetailsApi()
                            }
                        }
                    }
                }
            }

            monitor.subscribe(ApplicationStarted) {
                configureSessionStoreAutoSave()
                configureEventLogging()

                launch {
                    var backoff = 3.seconds
                    var attempt = 0
                    while (isActive && !shutdownRequested()) {
                        attempt++
                        try {
                            runBotLogin()
                            break
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Throwable) {
                            val retryable = config.protocol.autoRenewSession && (
                                e is IOException ||
                                    e is UrlSignException ||
                                    e is ServiceException ||
                                    e is OnlineException
                                )
                            if (!retryable) {
                                t.println(TextColors.brightRed("启动登录失败，进程即将退出：${e.message ?: e}"))
                                runCatching { bot.shutdown() }
                                halt(1)
                            }
                            t.println(
                                TextColors.brightYellow(
                                    "首次启动登录遇到临时异常 (第 $attempt 次): ${e.message}，将在 $backoff 后重试...",
                                ),
                            )
                            delay(backoff)
                            backoff = (backoff * 2).coerceAtMost(30.seconds)
                        }
                    }
                }
            }
        }
}

