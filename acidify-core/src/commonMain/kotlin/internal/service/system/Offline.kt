package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.proto.system.RegisterInfoResponse
import org.ntqqrev.acidify.internal.proto.system.UnRegisterInfo
import org.ntqqrev.acidify.internal.service.NoInputService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object Offline : NoInputService<String>("trpc.qq_new_tech.status_svc.StatusService.UnRegister") {
    override fun build(ctx: ServiceContext, payload: Unit): ByteArray = UnRegisterInfo(
        device = ctx.driver.buildDeviceInfo(),
    ).pbEncode()

    override fun parse(ctx: ServiceContext, payload: ByteArray): String =
        payload.pbDecode<RegisterInfoResponse>().message
}
