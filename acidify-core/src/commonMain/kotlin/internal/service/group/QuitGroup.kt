package org.ntqqrev.acidify.internal.service.group

import org.ntqqrev.acidify.internal.proto.oidb.QuitGroupReq
import org.ntqqrev.acidify.internal.service.NoOutputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbEncode

internal object QuitGroup : NoOutputOidbService<QuitGroup.Req>(0x1097, 1) {
    class Req(
        val groupUin: Long,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray =
        QuitGroupReq(
            groupCode = payload.groupUin,
        ).pbEncode()
}
