package org.ntqqrev.acidify.js

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.*
import org.ntqqrev.acidify.js.generated.*
import org.ntqqrev.acidify.js.spi.asKotlin
import org.ntqqrev.acidify.logging.LogHandler
import org.ntqqrev.acidify.logging.LogLevel
import org.ntqqrev.acidify.model.*
import kotlin.js.Promise

@JsExport
@JsName("AcidifyClient")
public class JsAcidifyClient private constructor(
    private val client: AcidifyClient<*>,
    public val pcAuth: JsPcAuthApi?,
    public val androidAuth: JsAndroidAuthApi?,
) {
    public val capabilities: JsProtocolCapabilities = client.capabilities.toJs()
    public val auth: JsAuthApi = pcAuth ?: androidAuth ?: JsAuthApi(client.auth, client.scope)
    public val messages: JsMessageApi = JsMessageApi(client.messages, client.scope)
    public val contacts: JsContactApi = JsContactApi(client.contacts, client.scope)
    public val groups: JsGroupApi = JsGroupApi(client.groups, client.scope)
    public val files: JsFileApi = JsFileApi(client.files, client.scope)
    public val sync: JsSyncApi = JsSyncApi(client.sync, client.scope)
    public val media: JsMediaApi = JsMediaApi(client.media, client.scope)
    public val faces: JsFaceApi = JsFaceApi(client.faces, client.scope)
    public val web: JsWebApi = JsWebApi(client.web, client.scope)
    public val mail: JsMailApi = JsMailApi(client.mail, client.scope)
    public val qzone: JsQzoneApi = JsQzoneApi(client.qzone, client.scope)
    public val groupAlbum: JsGroupAlbumApi = JsGroupAlbumApi(client.groupAlbum, client.scope)
    public val collections: JsCollectionApi = JsCollectionApi(client.collections, client.scope)
    public val dataline: JsDatalineApi = JsDatalineApi(client.dataline, client.scope)
    public val database: JsDatabaseApi = JsDatabaseApi(client.database, client.scope)

    public val uin: Long
        get() = client.uin

    public val uid: String
        get() = client.uid

    public val connectionState: JsConnectionState
        get() = client.connectionState.value.toJs()

    public fun sessionJson(): String = client.session.toJson()

    public fun onEvent(handler: (JsProtocolEvent) -> Unit): () -> Unit {
        val job = client.scope.launch {
            client.events.collect { event ->
                handler(event.toJs())
            }
        }
        return { job.cancel() }
    }

    public fun onConnectionState(handler: (JsConnectionState) -> Unit): () -> Unit {
        val job = client.scope.launch {
            client.connectionState.collect { state ->
                handler(state.toJs())
            }
        }
        return { job.cancel() }
    }

    @OptIn(UnsafeAcidifyApi::class)
    public fun onPacket(
        handler: (JsRawSsoPacket) -> Unit,
        command: String? = null,
    ): () -> Unit {
        val job = client.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            client.subscribePackets(command).collect { packet ->
                handler(packet.toJs())
            }
        }
        return { job.cancel() }
    }

    @OptIn(UnsafeAcidifyApi::class)
    public fun onPush(
        handler: (JsRawSsoPacketPush) -> Unit,
        command: String? = null,
    ): () -> Unit {
        val job = client.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            client.subscribePushes(command).collect { push ->
                handler(push.toJs())
            }
        }
        return { job.cancel() }
    }

    @OptIn(UnsafeAcidifyApi::class)
    public fun sendPacket(
        cmd: String,
        payload: ByteArray,
        options: JsSendPacketOptions? = null,
    ): Promise<JsSsoResponse> = client.scope.promise {
        val defaults = SendPacketOptions()
        client.sendPacket(
            cmd = cmd,
            payload = payload,
            options = SendPacketOptions(
                timeoutMillis = options?.timeoutMillis?.toLong() ?: defaults.timeoutMillis,
                requestType = options?.requestType?.toKotlin() ?: defaults.requestType,
                encryptType = options?.encryptType?.toKotlin() ?: defaults.encryptType,
                authenticating = options?.authenticating ?: defaults.authenticating,
                ssoReservedMsgType = options?.ssoReservedMsgType ?: defaults.ssoReservedMsgType,
            ),
        ).toJs()
    }

    public fun connect(): Promise<Unit> = client.scope.promise { client.connect() }

    public fun disconnect(reason: String = "Disconnected by client"): Promise<Unit> =
        client.scope.promise { client.disconnect(reason) }

    public fun close(): Promise<Unit> = client.scope.promise { client.close() }

    public companion object {
        @JsStatic
        public fun createPc(options: JsPcClientOptions): JsAcidifyClient {
            val appInfo = PcAppInfo.fromJson(options.appInfoJson)
            val session = options.sessionJson?.let { PcSessionStore.fromJson(it) } ?: PcSessionStore.empty()
            val config = buildClientConfig(
                identityResolver = options.identityResolver?.asKotlin(),
                faceDetailProvider = options.faceDetailProvider?.asKotlin(),
                minLogLevel = options.minLogLevel,
                onLog = options.onLog,
            )
            val client: PcClient = AcidifyClient.pc(
                appInfo = appInfo,
                session = session,
                signProvider = options.signProvider.asKotlin(),
                scope = options.scope.value,
                config = config,
            )
            return JsAcidifyClient(
                client = client,
                pcAuth = JsPcAuthApi(client.auth, client.scope),
                androidAuth = null,
            )
        }

        @JsStatic
        public fun createAndroid(options: JsAndroidClientOptions): JsAcidifyClient {
            val appInfo = AndroidAppInfo.fromJson(options.appInfoJson)
            val session = options.sessionJson?.let { AndroidSessionStore.fromJson(it) }
                ?: AndroidSessionStore.empty(
                    uin = requireNotNull(options.uin) { "uin is required when sessionJson is omitted" },
                    password = requireNotNull(options.password) { "password is required when sessionJson is omitted" },
                )
            val config = buildClientConfig(
                identityResolver = options.identityResolver?.asKotlin(),
                faceDetailProvider = options.faceDetailProvider?.asKotlin(),
                minLogLevel = options.minLogLevel,
                onLog = options.onLog,
            )
            val client: AndroidClient = AcidifyClient.android(
                appInfo = appInfo,
                session = session,
                signProvider = options.signProvider.asKotlin(),
                scope = options.scope.value,
                config = config,
            )
            return JsAcidifyClient(
                client = client,
                pcAuth = null,
                androidAuth = JsAndroidAuthApi(client.auth, client.scope),
            )
        }
    }
}

private fun buildClientConfig(
    identityResolver: org.ntqqrev.acidify.spi.IdentityResolver?,
    faceDetailProvider: org.ntqqrev.acidify.spi.FaceDetailProvider?,
    minLogLevel: String?,
    onLog: ((String, String, String, String?) -> Unit)?,
): ClientConfig {
    val defaults = ClientConfig()
    val parsedLevel = minLogLevel?.let { raw ->
        LogLevel.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
            ?: throw IllegalArgumentException("Unsupported log level: $raw")
    } ?: defaults.minLogLevel
    val logHandler = if (onLog != null) {
        LogHandler { level, tag, message, throwable ->
            onLog(level.name, tag, message, throwable?.stackTraceToString() ?: throwable?.message)
        }
    } else {
        defaults.logHandler
    }
    return ClientConfig(
        identityResolver = identityResolver ?: defaults.identityResolver,
        faceDetailProvider = faceDetailProvider ?: defaults.faceDetailProvider,
        minLogLevel = parsedLevel,
        logHandler = logHandler,
    )
}
