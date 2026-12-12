package org.ntqqrev.acidify.milky

import io.ktor.server.application.*
import io.ktor.server.plugins.di.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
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
) : CoroutineScope by application {
    public val bot: Bot<*>
        get() = _bot

    public val isBotOnline: Boolean
        get() = ::_bot.isInitialized && _bot.client.connectionState.value is ConnectionState.Online

    private lateinit var _bot: Bot<*>

    public class WebhookEndpoint(
        public val url: String,
        public val accessToken: String,
    )

    public val eventFlow: MutableSharedFlow<Event> = MutableSharedFlow(
        extraBufferCapacity = 100,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    init {
        val _ = application.monitor.subscribe(ApplicationStarted) {
            val _ = launch {
                _bot = application.dependencies.resolve<Bot<*>>()
                val logger = bot.client.createLogger("MilkyContext")
                bot.events.collect {
                    try {
                        val milkyEvent = transformBotEvent(it) ?: return@collect
                        eventFlow.emit(milkyEvent)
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

    context(scope: MediaSourceScope)
    public suspend fun resolveUri(uri: String): MediaSource =
        scope.track(uriResolver(uri))
}
