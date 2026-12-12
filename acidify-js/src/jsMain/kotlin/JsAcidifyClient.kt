package org.ntqqrev.acidify.js

import kotlinx.coroutines.launch
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.AndroidClient
import org.ntqqrev.acidify.ClientConfig
import org.ntqqrev.acidify.PcClient
import org.ntqqrev.acidify.js.api.JsAndroidAuthApi
import org.ntqqrev.acidify.js.api.JsAuthApi
import org.ntqqrev.acidify.js.api.JsContactApi
import org.ntqqrev.acidify.js.api.JsFaceApi
import org.ntqqrev.acidify.js.api.JsFileApi
import org.ntqqrev.acidify.js.api.JsGroupApi
import org.ntqqrev.acidify.js.api.JsMediaApi
import org.ntqqrev.acidify.js.api.JsMessageApi
import org.ntqqrev.acidify.js.api.JsPcAuthApi
import org.ntqqrev.acidify.js.api.JsSyncApi
import org.ntqqrev.acidify.js.api.JsWebApi
import org.ntqqrev.acidify.js.event.JsConnectionState
import org.ntqqrev.acidify.js.event.JsProtocolEvent
import org.ntqqrev.acidify.js.event.toJs
import org.ntqqrev.acidify.js.model.toLogHandler
import org.ntqqrev.acidify.js.model.toLogLevel
import org.ntqqrev.acidify.js.spi.asKotlin
import org.ntqqrev.acidify.model.AndroidAppInfo
import org.ntqqrev.acidify.model.AndroidSessionStore
import org.ntqqrev.acidify.model.PcAppInfo
import org.ntqqrev.acidify.model.PcSessionStore
import kotlin.js.Promise

@JsExport
@JsName("AcidifyClient")
public class JsAcidifyClient private constructor(
    private val client: AcidifyClient<*>,
    public val pcAuth: JsPcAuthApi?,
    public val androidAuth: JsAndroidAuthApi?,
) {
    public val capabilities: JsProtocolCapabilities = JsProtocolCapabilities(client.capabilities)
    public val auth: JsAuthApi = pcAuth ?: androidAuth ?: JsAuthApi(client, client.scope)
    public val messages: JsMessageApi = JsMessageApi(client, client.scope)
    public val contacts: JsContactApi = JsContactApi(client, client.scope)
    public val groups: JsGroupApi = JsGroupApi(client, client.scope)
    public val files: JsFileApi = JsFileApi(client, client.scope)
    public val sync: JsSyncApi = JsSyncApi(client, client.scope)
    public val media: JsMediaApi = JsMediaApi(client, client.scope)
    public val faces: JsFaceApi = JsFaceApi(client, client.scope)
    public val web: JsWebApi = JsWebApi(client, client.scope)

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

    public fun connect(): Promise<Unit> = client.scope.promise { client.connect() }

    public fun disconnect(reason: String = "Disconnected by client"): Promise<Unit> =
        client.scope.promise { client.disconnect(reason) }

    public fun close(): Promise<Unit> = client.scope.promise { client.close() }

    public companion object {
        @JsStatic
        public fun createPc(options: JsPcClientOptions): JsAcidifyClient {
            val appInfo = PcAppInfo.fromJson(options.appInfoJson)
            val session = options.sessionJson?.let { PcSessionStore.fromJson(it) } ?: PcSessionStore.empty()
            val defaults = ClientConfig()
            val config = ClientConfig(
                identityResolver = options.identityResolver?.asKotlin() ?: defaults.identityResolver,
                faceDetailProvider = options.faceDetailProvider?.asKotlin() ?: defaults.faceDetailProvider,
                minLogLevel = options.minLogLevel.toLogLevel(),
                logHandler = options.onLog.toLogHandler(),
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
                pcAuth = JsPcAuthApi(client, client.scope),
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
            val defaults = ClientConfig()
            val config = ClientConfig(
                identityResolver = options.identityResolver?.asKotlin() ?: defaults.identityResolver,
                faceDetailProvider = options.faceDetailProvider?.asKotlin() ?: defaults.faceDetailProvider,
                minLogLevel = options.minLogLevel.toLogLevel(),
                logHandler = options.onLog.toLogHandler(),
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
                androidAuth = JsAndroidAuthApi(client, client.scope),
            )
        }
    }
}
