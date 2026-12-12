package org.ntqqrev.acidify

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.serialization.json.Json
import org.ntqqrev.acidify.api.*
import org.ntqqrev.acidify.event.ProtocolEvent
import org.ntqqrev.acidify.exception.ServiceException
import org.ntqqrev.acidify.exception.UrlSignException
import org.ntqqrev.acidify.internal.context.AndroidProtocolDriver
import org.ntqqrev.acidify.internal.context.PacketTransport
import org.ntqqrev.acidify.internal.context.PcProtocolDriver
import org.ntqqrev.acidify.internal.context.ProtocolDriver
import org.ntqqrev.acidify.internal.context.PushRouter
import org.ntqqrev.acidify.internal.proto.system.KickNT
import org.ntqqrev.acidify.internal.proto.system.SsoSecureInfo
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.service.system.Alive
import org.ntqqrev.acidify.internal.service.system.Heartbeat
import org.ntqqrev.acidify.internal.util.pbDecode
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
import kotlin.time.Duration.Companion.seconds

public typealias PcClient = AcidifyClient<PcAuthApi>
public typealias AndroidClient = AcidifyClient<AndroidAuthApi>

private val criticalSignCommands = setOf(
    "wtlogin.trans_emp",
    "wtlogin.login",
    "MessageSvc.PbSendMsg",
)

private const val CMD_KICK_NT = "trpc.qq_new_tech.status_svc.StatusService.KickNT"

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
    internal val logger: Logger = createLogger("AcidifyClient")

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

    internal val serviceContext: ServiceContext = object : ServiceContext {
        override val driver: ProtocolDriver = this@AcidifyClient.driver
    }

    internal val transport: PacketTransport = PacketTransport(
        scope = scope,
        config = config.transport,
        driver = driver,
        logger = createLogger("PacketTransport"),
        onPush = { push ->
            if (push.command == CMD_KICK_NT) {
                handleKickPush(push.payload)
            } else {
                pushRouter.dispatch(push)
            }
        },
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
        try {
            transport.connect()
            connectionStateMut.value = ConnectionState.Connected
        } catch (e: Throwable) {
            connectionStateMut.value = ConnectionState.Disconnected
            throw e
        }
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
    ): SsoResponse {
        val sequence = transport.nextSequence()
        val secureInfo = signPacket(cmd, sequence, payload)
        return transport.sendPacket(
            command = cmd,
            payload = payload,
            sequence = sequence,
            ssoReservedMsgType = 0,
            timeoutMillis = timeoutMillis,
            ssoSecureInfo = secureInfo,
        )
    }

    internal suspend fun <T, R> callService(
        service: Service<T, R>,
        payload: T,
        timeoutMillis: Long = 10_000L,
        authenticating: Boolean = false,
    ): R {
        val sequence = transport.nextSequence()
        val body = service.build(serviceContext, payload)
        val secureInfo = signPacket(service.cmd, sequence, body)
        val response = transport.sendPacket(
            command = service.cmd,
            payload = body,
            sequence = sequence,
            ssoReservedMsgType = service.ssoReservedMsgTypeOverride ?: driver.defaultSsoReservedMsgType,
            timeoutMillis = timeoutMillis,
            requestType = service.ssoRequestType,
            encryptType = service.ssoEncryptType,
            ssoSecureInfo = secureInfo,
            authenticating = authenticating,
            disconnectOnTimeout = service === Alive || service === Heartbeat,
        )
        if (response.retCode != 0) {
            throw ServiceException(service.cmd, response.retCode, response.extra ?: "")
        }
        return service.parse(serviceContext, response.response)
    }

    internal suspend fun <R> callService(
        service: Service<Unit, R>,
        timeoutMillis: Long = 10_000L,
        authenticating: Boolean = false,
    ): R = callService(service, Unit, timeoutMillis, authenticating)

    internal suspend fun emitSessionUpdated() {
        eventsMut.emit(ProtocolEvent.SessionUpdated(session))
    }

    internal suspend fun markOnline() {
        connectionStateMut.value = ConnectionState.Online(session.uin, session.uid)
        startHeartbeat()
    }

    internal suspend fun markOffline() {
        stopHeartbeat()
        if (transport.isConnected) {
            connectionStateMut.value = ConnectionState.Connected
        } else {
            connectionStateMut.value = ConnectionState.Disconnected
        }
    }

    internal suspend fun startHeartbeat() {
        transport.startHeartbeat {
            var aliveCount = 0
            while (isActive) {
                aliveCount++
                try {
                    callService(Alive)
                    if (aliveCount % 27 == 0) {
                        callService(Heartbeat)
                        aliveCount = 0
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: ServiceException) {
                    val reason = e.extra.ifEmpty { "Heartbeat rejected with code ${e.retCode}" }
                    logger.e(e) { "Heartbeat invalidated session: $reason" }
                    transport.disconnect(reason, e)
                    break
                } catch (e: Exception) {
                    logger.w(e) { "Heartbeat send failed" }
                    if (!transport.isConnected) break
                }
                delay(10.seconds)
            }
        }
    }

    internal suspend fun stopHeartbeat() {
        transport.stopHeartbeat()
    }

    private suspend fun signPacket(cmd: String, sequence: Int, body: ByteArray): SsoSecureInfo? = try {
        driver.sign(cmd, sequence, body)?.let {
            SsoSecureInfo(sign = it.sign, token = it.token, extra = it.extra)
        }
    } catch (e: UrlSignException) {
        if (cmd in criticalSignCommands) throw e
        logger.w { "Failed to sign $cmd: ${e.message}" }
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logger.w(e) { "Unexpected error while signing $cmd" }
        null
    }

    private suspend fun handleKickPush(payload: ByteArray) {
        val reason = try {
            val kick = payload.pbDecode<KickNT>()
            "${kick.title}: ${kick.tip}"
        } catch (_: Exception) {
            "Kicked by server"
        }
        logger.w { "Received KickNT: $reason" }
        transport.disconnect(reason)
    }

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
