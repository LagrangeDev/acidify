package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.exception.OnlineException
import org.ntqqrev.acidify.internal.proto.system.OnlineBusinessInfo
import org.ntqqrev.acidify.internal.proto.system.RegisterInfo
import org.ntqqrev.acidify.internal.proto.system.RegisterInfoResponse
import org.ntqqrev.acidify.internal.service.NoInputService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object Online : NoInputService<Unit>("trpc.qq_new_tech.status_svc.StatusService.Register") {
    override fun build(ctx: ServiceContext, payload: Unit): ByteArray = RegisterInfo(
        guid = ctx.session.guid.toHexString(),
        currentVersion = ctx.appInfo.currentVersion,
        device = ctx.driver.buildDeviceInfo(),
        businessInfo = OnlineBusinessInfo(
            notifySwitch = 1,
            bindUinNotifySwitch = 1,
        ),
    ).pbEncode()

    override fun parse(ctx: ServiceContext, payload: ByteArray) {
        val message = payload.pbDecode<RegisterInfoResponse>().message
        if (message != "register success") {
            throw OnlineException(message)
        }
    }
}
