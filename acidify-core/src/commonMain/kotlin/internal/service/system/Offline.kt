package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.proto.system.RegisterInfoResponse
import org.ntqqrev.acidify.internal.proto.system.UnRegisterInfo
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object Offline : Service<Offline.Req, String>("trpc.qq_new_tech.status_svc.StatusService.UnRegister") {
    class Req(
        val userTrigger: Boolean = true,
    )

    override fun build(ctx: ServiceContext, payload: Req): ByteArray = UnRegisterInfo(
        regType = 0,
        device = ctx.driver.buildDeviceInfo(),
        triggerType = if (payload.userTrigger) 0 else 1,
    ).pbEncode()

    override fun parse(ctx: ServiceContext, payload: ByteArray): String =
        payload.pbDecode<RegisterInfoResponse>().message
}
