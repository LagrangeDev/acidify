package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient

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
     * Returns the account's cached or refreshed `skey`.
     */
    public suspend fun getSKey(): String = client.ticket.getSKey()

    /**
     * Returns the cached or refreshed `p_skey` for the given [domain].
     */
    public suspend fun getPSKey(domain: String): String = client.ticket.getPSKey(domain)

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
