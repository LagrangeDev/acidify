package org.ntqqrev.acidify.internal.service

import org.ntqqrev.acidify.model.SsoEncryptType
import org.ntqqrev.acidify.model.SsoRequestType

/**
 * Internal SSO service contract. Invisible outside `acidify-core`.
 */
internal abstract class Service<T, R>(val cmd: String) {
    open val ssoRequestType: SsoRequestType = SsoRequestType.D2Auth
    open val ssoEncryptType: SsoEncryptType = SsoEncryptType.WithD2Key
    open val ssoReservedMsgTypeOverride: Int? = null

    abstract fun build(ctx: ServiceContext, payload: T): ByteArray
    abstract fun parse(ctx: ServiceContext, payload: ByteArray): R
}

internal abstract class NoInputService<R>(cmd: String) : Service<Unit, R>(cmd)

internal abstract class NoOutputService<T>(cmd: String) : Service<T, Unit>(cmd) {
    override fun parse(ctx: ServiceContext, payload: ByteArray) = Unit
}
