package org.ntqqrev.acidify.model

/**
 * Optional overrides when sending a raw SSO packet.
 */
public data class SendPacketOptions(
    public val timeoutMillis: Long = 10_000L,
    public val requestType: SsoRequestType = SsoRequestType.D2Auth,
    public val encryptType: SsoEncryptType = SsoEncryptType.WithD2Key,
    public val authenticating: Boolean = false,
    public val ssoReservedMsgType: Int? = null,
)
