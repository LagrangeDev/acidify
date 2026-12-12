package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.service.EncryptType
import org.ntqqrev.acidify.internal.service.NoOutputService
import org.ntqqrev.acidify.internal.service.RequestType
import org.ntqqrev.acidify.internal.service.ServiceContext

internal object Alive : NoOutputService<Unit>("Heartbeat.Alive") {
    override val ssoRequestType: RequestType = RequestType.Simple
    override val ssoEncryptType: EncryptType = EncryptType.None

    override fun build(ctx: ServiceContext, payload: Unit): ByteArray =
        byteArrayOf(0, 0, 0, 4)
}
