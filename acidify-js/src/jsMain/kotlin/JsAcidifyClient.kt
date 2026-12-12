package org.ntqqrev.acidify.js

import kotlinx.coroutines.promise
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.AndroidClient
import org.ntqqrev.acidify.ClientConfig
import org.ntqqrev.acidify.PcClient
import org.ntqqrev.acidify.js.api.JsAndroidAuthApi
import org.ntqqrev.acidify.js.api.JsAuthApi
import org.ntqqrev.acidify.js.api.JsMessageApi
import org.ntqqrev.acidify.js.api.JsPcAuthApi
import org.ntqqrev.acidify.js.spi.asKotlin
import org.ntqqrev.acidify.model.AndroidAppInfo
import org.ntqqrev.acidify.model.AndroidSessionStore
import org.ntqqrev.acidify.model.PcAppInfo
import org.ntqqrev.acidify.model.PcSessionStore
import kotlin.js.JsExport
import kotlin.js.JsName
import kotlin.js.JsStatic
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

    public val uin: Long
        get() = client.uin

    public val uid: String
        get() = client.uid

    public fun connect(): Promise<Unit> = client.scope.promise { client.connect() }

    public fun disconnect(reason: String = "Disconnected by client"): Promise<Unit> =
        client.scope.promise { client.disconnect(reason) }

    public fun close(): Promise<Unit> = client.scope.promise { client.close() }

    public companion object {
        @JsStatic
        public fun createPc(options: JsPcClientOptions): JsAcidifyClient {
            val appInfo = PcAppInfo.fromJson(options.appInfoJson)
            val session = options.sessionJson?.let { PcSessionStore.fromJson(it) } ?: PcSessionStore.empty()
            val config = ClientConfig(
                identityResolver = options.identityResolver?.asKotlin() ?: ClientConfig().identityResolver,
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
            val config = ClientConfig(
                identityResolver = options.identityResolver?.asKotlin() ?: ClientConfig().identityResolver,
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
