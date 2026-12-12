package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.model.AndroidSessionStore

/**
 * Non-blocking step result for Android / Harmony password login, allowing UI or HTTP callers
 * to drive captcha and SMS verification without suspending on in-process callbacks.
 */
public sealed interface PasswordLoginStep {
    public data class Success(
        public val session: AndroidSessionStore,
    ) : PasswordLoginStep

    public data class NeedCaptcha(
        public val captchaUrl: String,
    ) : PasswordLoginStep

    public data class NeedSms(
        public val countryCode: String,
        public val phone: String,
        public val smsUrl: String,
    ) : PasswordLoginStep

    public data class NeedDeviceLock(
        public val countryCode: String,
        public val phone: String,
        public val smsUrl: String,
    ) : PasswordLoginStep

    public data class Failed(
        public val state: Int,
        public val tag: String = "",
        public val message: String = "",
    ) : PasswordLoginStep
}
