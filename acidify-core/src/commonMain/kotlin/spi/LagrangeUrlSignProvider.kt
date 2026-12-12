package org.ntqqrev.acidify.spi

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.*
import io.ktor.client.plugins.auth.*
import io.ktor.client.plugins.auth.providers.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.ntqqrev.acidify.exception.UrlSignException

/**
 * HTTP [SignProvider] targeting Lagrange V2 Sign API.
 *
 * Uses [SignRequest] metadata directly (no need to duplicate `guid`/`qua` in the constructor)
 * and accepts an optional caller-managed [httpClient] for custom proxy/TLS configuration.
 */
public class LagrangeUrlSignProvider(
    public val url: String,
    public val token: String,
    public val fallbackUin: Long = 0L,
    public val httpProxy: String? = null,
    httpClient: HttpClient? = null,
) : SignProvider {
    private val signUrl = Url(url)
    private val jsonModule = Json { ignoreUnknownKeys = true }

    private val client: HttpClient = httpClient ?: HttpClient {
        install(ContentNegotiation) {
            json(jsonModule)
        }
        if (token.isNotEmpty()) {
            install(Auth) {
                bearer {
                    loadTokens {
                        BearerTokens(token, null)
                    }
                }
            }
        }
        engine {
            if (!httpProxy.isNullOrEmpty()) {
                proxy = ProxyBuilder.http(Url(httpProxy))
            }
        }
    }

    override suspend fun sign(request: SignRequest): SignResult? {
        val qua = request.qua
        if (qua.startsWith("V1_LNX_") && request.cmd !in linuxCommandWhitelist) {
            return null
        }
        if ((qua.startsWith("V1_MAC_") || qua.startsWith("V1_WIN_")) && request.cmd !in macAndWinCommandWhitelist) {
            return null
        }
        val effectiveUin = request.uin.takeIf { it != 0L } ?: fallbackUin
        val resp = client.post {
            url {
                takeFrom(signUrl)
                appendPathSegments("api", "sign", "sec-sign")
            }
            contentType(ContentType.Application.Json)
            setBody(
                LagrangeUrlSignRequest(
                    command = request.cmd,
                    seq = request.seq,
                    body = request.payload.toHexString(),
                    uin = effectiveUin,
                    guid = request.guid.toHexString(),
                    qua = qua,
                ),
            )
        }
        val respBody = resp.body<LagrangeUrlSignResponse>()
        if (respBody.code != 0 || respBody.value == null) {
            throw UrlSignException(respBody.message ?: "", respBody.code)
        }
        val value = respBody.value
        return SignResult(
            sign = value.sign.hexToByteArray(),
            token = value.token.hexToByteArray(),
            extra = value.extra.hexToByteArray(),
        )
    }
}

@Serializable
private class LagrangeUrlSignRequest(
    val command: String,
    val seq: Int,
    val body: String,
    val uin: Long,
    val guid: String,
    val qua: String,
)

@Serializable
private class LagrangeUrlSignResponse(
    val code: Int = 0,
    val message: String? = null,
    val value: LagrangeUrlSignValue? = null,
)

@Serializable
private class LagrangeUrlSignValue(
    @SerialName("sec_sign") val sign: String,
    @SerialName("sec_token") val token: String,
    @SerialName("sec_extra") val extra: String,
)
