package org.ntqqrev.acidify.bot

/**
 * Opinionated PC login flow: existing tickets -> EasyLogin renewal -> QR code fallback.
 */
public suspend fun PcBot.login(
    queryIntervalMillis: Long = 3_000L,
    expectedUin: Long? = null,
) {
    client.connect()
    // TODO: compose client.auth.online() -> client.auth.renewTickets() -> QR polling + start reconnect supervisor
    TODO("Implement PcBot.login orchestration")
}

/**
 * Opinionated Android / Harmony login flow wrapping [org.ntqqrev.acidify.api.AndroidAuthApi]
 * step primitives into callback-driven verification for CLI / bot hosts.
 */
public suspend fun AndroidBot.login(
    onRequireCaptchaTicket: suspend (captchaUrl: String) -> String,
    onRequireSmsCode: suspend (countryCode: String, phone: String, smsUrl: String) -> String,
) {
    client.connect()
    // TODO: drive client.auth.startPasswordLogin() / submitCaptcha() / requestSmsCode() / submitSmsCode()
    TODO("Implement AndroidBot.login orchestration")
}
