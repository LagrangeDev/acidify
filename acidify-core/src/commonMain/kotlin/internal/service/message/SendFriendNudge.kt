package org.ntqqrev.acidify.internal.service.message

import org.ntqqrev.acidify.internal.proto.oidb.PokeReq
import org.ntqqrev.acidify.internal.service.NoOutputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbEncode

internal object SendFriendNudge : NoOutputOidbService<SendFriendNudge.Req>(0xed3, 1) {
    class Req(
        val friendUin: Long,
        val isSelf: Boolean = false,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray =
        PokeReq(
            targetUin = if (payload.isSelf) ctx.uin else payload.friendUin,
            groupUin = 0,
            friendUin = payload.friendUin,
            nudgeType = 0,
        ).pbEncode()
}
