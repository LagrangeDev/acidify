package org.ntqqrev.acidify.spi

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.ntqqrev.acidify.exception.UrlSignException

/**
 * HTTP [AndroidSignProvider] implementation supporting `/sign`, `/energy`, and `/get_tlv553`.
 */
public class AndroidUrlSignProvider(
    public val url: String,
    public val httpProxy: String? = null,
    httpClient: HttpClient? = null,
) : AndroidSignProvider {
    private val base = Url(url)

    private val client: HttpClient = httpClient ?: HttpClient {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
        engine {
            if (!httpProxy.isNullOrEmpty()) {
                proxy = ProxyBuilder.http(Url(httpProxy))
            }
        }
    }

    override suspend fun sign(request: SignRequest): SignResult {
        val resp = client.post {
            url {
                takeFrom(base)
                appendPathSegments("sign")
            }
            contentType(ContentType.Application.Json)
            setBody(
                AndroidUrlSignRequest(
                    uin = request.uin,
                    cmd = request.cmd,
                    buffer = request.payload.toHexString(),
                    guid = request.guid.toHexString(),
                    seq = request.seq,
                    version = request.version,
                    qua = request.qua,
                ),
            )
        }
        if (resp.status != HttpStatusCode.OK) {
            throw UrlSignException(resp.status.description, resp.status.value)
        }
        val respBody = resp.body<AndroidUrlSignResponse<AndroidUrlSignValue>>()
        if (respBody.code != 0 || respBody.data == null) {
            throw UrlSignException(respBody.msg, respBody.code)
        }
        return SignResult(
            sign = respBody.data.sign.hexToByteArray(),
            token = respBody.data.token.hexToByteArray(),
            extra = respBody.data.extra.hexToByteArray(),
        )
    }

    override suspend fun energy(
        uin: Long,
        data: String,
        guid: String,
        ver: String,
        version: String,
        qua: String,
    ): ByteArray {
        val resp = client.post {
            url {
                takeFrom(base)
                appendPathSegments("energy")
            }
            contentType(ContentType.Application.Json)
            setBody(
                AndroidUrlEnergyRequest(
                    uin = uin,
                    data = data,
                    guid = guid,
                    ver = ver,
                    version = version,
                    qua = qua,
                ),
            )
        }
        if (resp.status != HttpStatusCode.OK) {
            throw UrlSignException(resp.status.description, resp.status.value)
        }
        val respBody = resp.body<AndroidUrlSignResponse<String>>()
        if (respBody.code != 0 || respBody.data == null) {
            throw UrlSignException(respBody.msg, respBody.code)
        }
        return respBody.data.hexToByteArray()
    }

    override suspend fun debugXwid(
        uin: Long,
        data: String,
        guid: String,
        version: String,
        qua: String,
    ): ByteArray {
        val resp = client.post {
            url {
                takeFrom(base)
                appendPathSegments("get_tlv553")
            }
            contentType(ContentType.Application.Json)
            setBody(
                AndroidUrlDebugXwidRequest(
                    uin = uin,
                    data = data,
                    guid = guid,
                    version = version,
                    qua = qua,
                ),
            )
        }
        if (resp.status != HttpStatusCode.OK) {
            throw UrlSignException(resp.status.description, resp.status.value)
        }
        val respBody = resp.body<AndroidUrlSignResponse<String>>()
        if (respBody.code != 0 || respBody.data == null) {
            throw UrlSignException(respBody.msg, respBody.code)
        }
        return respBody.data.hexToByteArray()
    }
}

@Serializable
private data class AndroidUrlSignRequest(
    val uin: Long,
    val cmd: String,
    val buffer: String,
    val guid: String,
    val seq: Int,
    val version: String,
    val qua: String,
)

@Serializable
private data class AndroidUrlEnergyRequest(
    val uin: Long,
    val data: String,
    val guid: String,
    val ver: String,
    val version: String,
    val qua: String,
)

@Serializable
private data class AndroidUrlDebugXwidRequest(
    val uin: Long,
    val data: String,
    val guid: String,
    val version: String,
    val qua: String,
)

@Serializable
private data class AndroidUrlSignResponse<T>(
    val code: Int = 0,
    val msg: String = "",
    val data: T? = null,
)

@Serializable
private data class AndroidUrlSignValue(
    val sign: String,
    val token: String,
    val extra: String,
)
