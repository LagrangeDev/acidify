package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.service.NoOutputService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.model.SsoEncryptType
import org.ntqqrev.acidify.model.SsoRequestType

internal object Alive : NoOutputService<Unit>("Heartbeat.Alive") {
    override val ssoRequestType: SsoRequestType = SsoRequestType.Simple
    override val ssoEncryptType: SsoEncryptType = SsoEncryptType.None

    override fun build(ctx: ServiceContext, payload: Unit): ByteArray =
        byteArrayOf(0, 0, 0, 4)
}
