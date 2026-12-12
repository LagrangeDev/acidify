package org.ntqqrev.acidify.internal.service.friend

import org.ntqqrev.acidify.internal.proto.oidb.SetFriendCategoryReq
import org.ntqqrev.acidify.internal.service.NoOutputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbEncode

internal object SetFriendCategory : NoOutputOidbService<SetFriendCategory.Req>(0x10eb, 1) {
    class Req(
        val targetUid: String,
        val categoryId: Int,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray =
        SetFriendCategoryReq(
            targetUid = payload.targetUid,
            categoryId = payload.categoryId,
        ).pbEncode()
}
