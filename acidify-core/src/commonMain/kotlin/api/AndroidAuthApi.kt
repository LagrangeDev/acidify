package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient

/**
 * Step-driven authentication primitives for Android / Harmony accounts.
 */
public class AndroidAuthApi internal constructor(
    private val client: AcidifyClient<*>,
) : AuthApi {
    public suspend fun startPasswordLogin(): PasswordLoginStep =
        TODO("WtLogin.AndroidLogin.Tgtgt")

    public suspend fun submitCaptcha(ticket: String): PasswordLoginStep =
        TODO("WtLogin.AndroidLogin.SubmitCaptchaTicket")

    public suspend fun requestSmsCode(): PasswordLoginStep =
        TODO("WtLogin.AndroidLogin.FetchSMSCode")

    public suspend fun submitSmsCode(smsCode: String): PasswordLoginStep =
        TODO("WtLogin.AndroidLogin.SubmitSMSCode")

    override suspend fun online(): Unit =
        TODO("AndroidInfoSync")

    override suspend fun offline(): Unit =
        TODO("BotOffline")
}
