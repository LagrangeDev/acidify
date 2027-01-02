package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.service.system.FetchPSKey
import org.ntqqrev.acidify.model.ClientKeyInfo
import org.ntqqrev.acidify.model.PtloginCipher

/**
 * Web ticket, cookie, and CSRF token operations.
 */
public class WebApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    /**
     * Fetches a temporary client key used for web SSO jump flows.
     */
    public suspend fun getClientKey(): String = client.ticket.getClientKey()

    /**
     * Fetches a temporary web SSO client key along with its key index and lifetime.
     */
    public suspend fun getClientKeyInfo(): ClientKeyInfo = client.ticket.getClientKeyInfo()

    /**
     * Fetches the `OidbSvcTrpcTcp.0x773_0` AES-128 key and ticket used for the
     * desktop web quick-login (`localhost.ptlogin2.qq.com`) relay channel.
     */
    public suspend fun getPtloginCipher(): PtloginCipher = client.ticket.getPtloginCipher()

    /**
     * Returns the account's cached or refreshed `skey`.
     */
    public suspend fun getSKey(): String = client.ticket.getSKey()

    /**
     * Returns the cached or refreshed `p_skey` for the given [domain].
     */
    public suspend fun getPSKey(domain: String): String = client.ticket.getPSKey(domain)

    /**
     * Fetches the reserved `p_skey` for the given [domain].
     */
    public suspend fun fetchPSKeyReserved(domain: String): String =
        client.callService(FetchPSKey.Reserved, listOf(domain))[domain]
            ?: throw IllegalStateException("Failed to fetch reserved PSKey for domain: $domain")

    /**
     * Composes web cookies (`p_uin`, `p_skey`, `skey`, `uin`) for the given [domain].
     */
    public suspend fun getCookies(domain: String): Map<String, String> = client.ticket.getCookies(domain)

    /**
     * Computes the `bkn` CSRF token from `skey`.
     */
    public suspend fun getCsrfToken(): Int = client.ticket.getCsrfToken()

    /**
     * Computes the `bkn` CSRF token from the `p_skey` of the given [domain].
     */
    public suspend fun getCsrfToken(domain: String): Int = client.ticket.getCsrfToken(domain)
}
