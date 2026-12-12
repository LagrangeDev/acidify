package org.ntqqrev.acidify

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import org.ntqqrev.acidify.api.*
import org.ntqqrev.acidify.event.ProtocolEvent
import org.ntqqrev.acidify.internal.context.AndroidProtocolDriver
import org.ntqqrev.acidify.internal.context.PacketTransport
import org.ntqqrev.acidify.internal.context.PcProtocolDriver
import org.ntqqrev.acidify.internal.context.ProtocolDriver
import org.ntqqrev.acidify.internal.context.PushRouter
import org.ntqqrev.acidify.logging.Logger
import org.ntqqrev.acidify.model.AndroidAppInfo
import org.ntqqrev.acidify.model.AndroidSessionStore
import org.ntqqrev.acidify.model.AppInfo
import org.ntqqrev.acidify.model.PcAppInfo
import org.ntqqrev.acidify.model.PcSessionStore
import org.ntqqrev.acidify.model.RawSsoPush
import org.ntqqrev.acidify.model.SessionStore
import org.ntqqrev.acidify.model.SsoResponse
import org.ntqqrev.acidify.spi.AndroidSignProvider
import org.ntqqrev.acidify.spi.SignProvider

public typealias PcClient = AcidifyClient<PcAuthApi>
public typealias AndroidClient = AcidifyClient<AndroidAuthApi>

/**
 * Stateless NTQQ protocol client core supporting both PC ([PcAuthApi]) and
 * Android / Harmony ([AndroidAuthApi]) protocols through a unified client surface.
 *
 * Construction performs no network I/O and installs no implicit caches or background timers.
 */
public class AcidifyClient<out A : AuthApi> internal constructor(
    internal val driver: ProtocolDriver,
    authFactory: (AcidifyClient<A>) -> A,
    public val scope: CoroutineScope,
    public val config: ClientConfig = ClientConfig(),
) {
    private val ownsHttpClient: Boolean = config.httpClient == null

    internal val httpClient: HttpClient = config.httpClient ?: HttpClient {
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    coerceInputValues = true
                },
            )
        }
    }

    public val appInfo: AppInfo
        get() = driver.appInfo

    public val session: SessionStore
        get() = driver.session

    public val capabilities: ProtocolCapabilities
        get() = driver.capabilities

    private val connectionStateMut = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    public val connectionState: StateFlow<ConnectionState> = connectionStateMut.asStateFlow()

    private val eventsMut = MutableSharedFlow<ProtocolEvent>(
        extraBufferCapacity = config.eventBuffer.extraCapacity,
        onBufferOverflow = config.eventBuffer.onOverflow,
    )
    public val events: SharedFlow<ProtocolEvent> = eventsMut.asSharedFlow()

    internal val pushRouter: PushRouter = PushRouter(config.eventBuffer)

    @UnsafeAcidifyApi
    public val rawPushes: SharedFlow<RawSsoPush>
        get() = pushRouter.rawPushes

    internal val transport: PacketTransport = PacketTransport(
        config = config.transport,
        logger = createLogger("PacketTransport"),
        onPush = { push -> pushRouter.dispatch(push) },
        onDisconnect = { reason, cause ->
            connectionStateMut.value = ConnectionState.Disconnected
            eventsMut.emit(ProtocolEvent.Disconnected(reason, cause))
        },
    )

    public val auth: A = authFactory(this)
    public val messages: MessageApi = MessageApi(this)
    public val contacts: ContactApi = ContactApi(this)
    public val groups: GroupApi = GroupApi(this)
    public val sync: SyncApi = SyncApi(this)
    public val media: MediaApi = MediaApi(this)
    public val faces: FaceApi = FaceApi(this)
    public val web: WebApi = WebApi(this)

    public val uin: Long
        get() = session.uin.takeIf { it != 0L } ?: error("Client is not authenticated")

    public val uid: String
        get() = session.uid.takeIf { it.isNotEmpty() } ?: error("Client is not authenticated")

    public fun createLogger(tag: String): Logger =
        Logger(tag, config.minLogLevel, config.logHandler)

    public suspend fun connect() {
        connectionStateMut.value = ConnectionState.Connecting
        transport.connect()
        connectionStateMut.value = ConnectionState.Connected
    }

    public suspend fun disconnect(reason: String = "Disconnected by client") {
        connectionStateMut.value = ConnectionState.Closing
        transport.disconnect(reason)
        connectionStateMut.value = ConnectionState.Disconnected
    }

    public suspend fun close() {
        disconnect("Client closed")
        if (ownsHttpClient) {
            httpClient.close()
        }
    }

    @UnsafeAcidifyApi
    public suspend fun sendPacket(
        cmd: String,
        payload: ByteArray,
        timeoutMillis: Long = 10_000L,
    ): SsoResponse = transport.sendPacket(cmd, payload, timeoutMillis)

    public companion object {
        public fun pc(
            appInfo: PcAppInfo,
            session: PcSessionStore,
            signProvider: SignProvider,
            scope: CoroutineScope,
            config: ClientConfig = ClientConfig(),
        ): PcClient = AcidifyClient(
            driver = PcProtocolDriver(appInfo, session, signProvider),
            authFactory = ::PcAuthApi,
            scope = scope,
            config = config,
        )

        public fun android(
            appInfo: AndroidAppInfo,
            session: AndroidSessionStore,
            signProvider: AndroidSignProvider,
            scope: CoroutineScope,
            config: ClientConfig = ClientConfig(),
        ): AndroidClient = AcidifyClient(
            driver = AndroidProtocolDriver(appInfo, session, signProvider),
            authFactory = ::AndroidAuthApi,
            scope = scope,
            config = config,
        )
    }
}
