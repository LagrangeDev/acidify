package org.ntqqrev.acidify.internal.service.friend

import org.ntqqrev.acidify.internal.proto.oidb.DeleteFriendCategoryReq
import org.ntqqrev.acidify.internal.service.NoOutputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbEncode

internal object DeleteFriendCategory : NoOutputOidbService<Int>(0x1125, 1) {
    override fun buildOidb(ctx: ServiceContext, payload: Int): ByteArray = DeleteFriendCategoryReq(
        id = payload.toUInt().toLong(),
    ).pbEncode()
}
