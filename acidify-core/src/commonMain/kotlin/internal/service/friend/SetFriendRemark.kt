package org.ntqqrev.acidify.internal.service.friend

import org.ntqqrev.acidify.internal.proto.oidb.SetFriendRemarkReq
import org.ntqqrev.acidify.internal.service.NoOutputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbEncode

internal object SetFriendRemark : NoOutputOidbService<SetFriendRemark.Req>(0x10cc, 1) {
    class Req(
        val targetUid: String,
        val remark: String,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray =
        SetFriendRemarkReq(
            targetUid = payload.targetUid,
            remark = payload.remark,
        ).pbEncode()
}
