package org.ntqqrev.acidify.internal.context

import io.ktor.client.plugins.cookies.*
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.ProtocolKind
import org.ntqqrev.acidify.exception.WebApiException
import org.ntqqrev.acidify.internal.service.system.AndroidFetchClientKey
import org.ntqqrev.acidify.internal.service.system.FetchClientKey
import org.ntqqrev.acidify.internal.service.system.FetchPSKey
import org.ntqqrev.acidify.internal.service.system.FetchPtloginCipher
import org.ntqqrev.acidify.internal.util.RetryPolicy
import org.ntqqrev.acidify.internal.util.withRetry
import org.ntqqrev.acidify.model.ClientKeyInfo
import org.ntqqrev.acidify.model.PtloginCipher
import kotlin.time.Clock

internal class TicketContext(private val client: AcidifyClient<*>) {
    private class KeyWithLifetime(var value: String, var expireTime: Long) {
        companion object {
            fun dummy() = KeyWithLifetime("", 0L)

            fun create(key: String, lifetimeSeconds: Long): KeyWithLifetime {
                val expireTime = Clock.System.now().epochSeconds + lifetimeSeconds
                return KeyWithLifetime(key, expireTime)
            }
        }

        fun isValid(): Boolean = Clock.System.now().epochSeconds < expireTime

        fun refreshWith(newKey: String, lifetimeSeconds: Long) {
            value = newKey
            expireTime = Clock.System.now().epochSeconds + lifetimeSeconds
        }

        fun clear() {
            value = ""
            expireTime = 0L
        }
    }

    private val logger = client.createLogger("TicketContext")
    private val currentSKey = KeyWithLifetime.dummy()
    private val sKeyMutex = Mutex()
    private val psKeyCache = mutableMapOf<String, KeyWithLifetime>()
    private val psKeyQueryMutex = Mutex()

    internal suspend fun clear() {
        sKeyMutex.withLock {
            currentSKey.clear()
        }
        psKeyQueryMutex.withLock {
            psKeyCache.clear()
        }
    }

    internal suspend fun getClientKeyInfo(): ClientKeyInfo = when (client.capabilities.kind) {
        ProtocolKind.PC -> client.callService(FetchClientKey)
        ProtocolKind.ANDROID, ProtocolKind.HARMONY -> ClientKeyInfo(
            clientKey = client.callService(AndroidFetchClientKey),
            keyIndex = 19,
            expireTime = 1800L,
        )
    }

    internal suspend fun getClientKey(): String = getClientKeyInfo().clientKey

    internal suspend fun getPtloginCipher(): PtloginCipher = client.callService(FetchPtloginCipher)

    internal suspend fun getSKey(): String = sKeyMutex.withLock {
        if (currentSKey.isValid()) {
            return@withLock currentSKey.value
        }
        val clientKey = getClientKey()
        val jump =
            "https%3A%2F%2Fh5.qzone.qq.com%2Fqqnt%2Fqzoneinpcqq%2Ffriend%3Frefresh%3D0%26clientuin%3D0%26darkMode%3D0&keyindex=19&random=2599"
        val urlString = "https://ssl.ptlogin2.qq.com/jump" +
            "?ptlang=1033" +
            "&clientuin=${client.uin}" +
            "&clientkey=$clientKey" +
            "&u1=$jump"

        val skey = try {
            val redirectlessClient = client.httpClient.config {
                install(HttpCookies)
                followRedirects = false
            }
            try {
                withRetry(
                    policy = RetryPolicy(maxAttempts = 5),
                    onRetry = { attempt, cause, nextDelay ->
                        logger.w(cause) {
                            "Failed to fetch SKey (attempt $attempt), retrying in ${nextDelay.inWholeMilliseconds}ms"
                        }
                    },
                ) {
                    val resp = redirectlessClient.get(urlString)
                    val cookie = resp.setCookie().firstOrNull { it.name == "skey" }
                        ?: redirectlessClient.cookies(urlString).firstOrNull { it.name == "skey" }
                    cookie?.value ?: throw WebApiException("Failed to fetch SKey", resp.status.value)
                }
            } finally {
                redirectlessClient.close()
            }
        } catch (e: WebApiException) {
            val fallback = client.driver.fallbackSKey() ?: throw e
            logger.w { "Failed to refresh SKey via URL, falling back to cached SessionStore SKey (may be expired)" }
            fallback
        }

        currentSKey.refreshWith(skey, 86400L)
        skey
    }

    internal suspend fun getPSKey(domain: String): String {
        psKeyQueryMutex.withLock {
            psKeyCache[domain]?.let {
                if (it.isValid()) {
                    return it.value
                }
            }
        }
        val newKeys = client.callService(FetchPSKey.Normal, listOf(domain))
        val newKey = newKeys[domain]
            ?: throw IllegalStateException("Failed to fetch PSKey for domain: $domain")
        psKeyQueryMutex.withLock {
            psKeyCache[domain] = KeyWithLifetime.create(newKey, 86400L)
        }
        return newKey
    }

    internal suspend fun getCsrfToken(): Int = computeCsrfToken(getSKey())

    internal suspend fun getCsrfToken(domain: String): Int = computeCsrfToken(getPSKey(domain))

    internal suspend fun getCookies(domain: String): Map<String, String> = mapOf(
        "p_uin" to "o${client.uin}",
        "p_skey" to getPSKey(domain),
        "skey" to getSKey(),
        "uin" to "o${client.uin}",
    )

    private fun computeCsrfToken(key: String): Int {
        var hash = 5381
        for (element in key) {
            hash += (hash shl 5) + element.code
        }
        return hash and 0x7fffffff
    }
}
