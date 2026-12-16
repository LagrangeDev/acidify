package org.ntqqrev.acidify.milky

import io.ktor.server.application.*
import io.ktor.server.plugins.di.*
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import org.ntqqrev.acidify.ConnectionState
import org.ntqqrev.acidify.bot.Bot
import org.ntqqrev.acidify.milky.transform.transformBotEvent
import org.ntqqrev.acidify.spi.MediaSource
import org.ntqqrev.milky.Event

public open class MilkyContext(
    public val application: Application,
    public val implName: String,
    public val implVersion: String,
    public val protocolOs: String,
    public val httpAccessToken: String,
    public val webhookEndpoints: List<WebhookEndpoint>,
    public val reportSelfMessage: Boolean,
    public val uriResolver: suspend (uri: String) -> MediaSource,
    public val codec: Codec,
    public val httpHost: String = "127.0.0.1",
    public val allowEventQueryToken: Boolean = true,
    initialBot: Bot<*>? = null,
) : CoroutineScope by application {
    private val botRef = atomic<Bot<*>?>(initialBot)

    public val botOrNull: Bot<*>?
        get() = botRef.value

    public val bot: Bot<*>
        get() = botRef.value ?: error("MilkyContext.bot is not initialized yet")

    public val isBotOnline: Boolean
        get() = botRef.value?.client?.connectionState?.value is ConnectionState.Online

    public class WebhookEndpoint(
        public val url: String,
        public val accessToken: String,
    )

    public val eventFlow: MutableSharedFlow<Event> = MutableSharedFlow(
        extraBufferCapacity = 100,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    private val droppedEventCount = atomic(0L)

    private val eventChannel = Channel<Event>(
        capacity = 100,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
        onUndeliveredElement = { event ->
            val total = droppedEventCount.incrementAndGet()
            botRef.value?.client?.createLogger("MilkyContext")?.w {
                "事件缓冲已满，丢弃最旧事件 ${event::class.simpleName}（累计丢弃 $total）"
            }
        },
    )

    init {
        val _ = application.monitor.subscribe(ApplicationStarted) {
            // dependencies.resolve 是 suspend 函数，不能在非挂起的 monitor 回调里直接调用；
            // 放入协程中解析（解析完成前 botOrNull 为 null，HTTP 层按 503 处理）
            val _ = launch {
                val resolvedBot = botRef.value ?: application.dependencies.resolve<Bot<*>>().also {
                    botRef.value = it
                }
                val _ = launch {
                    for (event in eventChannel) {
                        eventFlow.emit(event)
                    }
                }
                val _ = launch {
                    val logger = resolvedBot.client.createLogger("MilkyContext")
                    resolvedBot.events.collect {
                        try {
                            val milkyEvent = transformBotEvent(it) ?: return@collect
                            val _ = eventChannel.trySend(milkyEvent)
                        } catch (e: Exception) {
                            if (e is CancellationException) {
                                currentCoroutineContext().ensureActive()
                            }
                            logger.w(e) { "处理事件 ${it::class.simpleName} 时发生错误" }
                        }
                    }
                }
            }
        }
    }

    context(scope: MediaSourceScope)
    public suspend fun resolveUri(uri: String): MediaSource =
        scope.track(uriResolver(uri))
}
