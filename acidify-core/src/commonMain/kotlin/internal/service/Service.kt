package org.ntqqrev.acidify.internal.service

/**
 * Internal SSO service contract. Invisible outside `acidify-core`.
 */
internal interface Service<in Req, out Resp> {
    val cmd: String
    val requestType: RequestType
        get() = RequestType.D2Auth
    val encryptType: EncryptType
        get() = EncryptType.EncryptD2Key

    fun build(payload: Req): ByteArray
    fun parse(response: ByteArray): Resp
}
