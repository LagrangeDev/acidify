package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient

public class WebApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    public suspend fun getSKey(): String = TODO("TicketContext.getSKey")
    public suspend fun getPSKey(domain: String): String = TODO("TicketContext.getPSKey")
    public suspend fun getCookies(domain: String): Map<String, String> = TODO("Compose cookies")
    public suspend fun getCsrfToken(): Int = TODO("TicketContext.getCsrfToken")
}
