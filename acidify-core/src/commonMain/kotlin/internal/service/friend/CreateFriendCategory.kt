package org.ntqqrev.acidify.internal.service.friend

import org.ntqqrev.acidify.internal.proto.oidb.AddFriendCategoryReq
import org.ntqqrev.acidify.internal.proto.oidb.AddFriendCategoryResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.FriendCategory

internal object CreateFriendCategory : OidbService<CreateFriendCategory.Req, FriendCategory>(0x1124, 1) {
    class Req(
        val name: String,
        val sortId: Int,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray = AddFriendCategoryReq(
        name = payload.name,
        sortId = payload.sortId.toUInt().toLong(),
    ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): FriendCategory {
        val groupInfo = payload.pbDecode<AddFriendCategoryResp>().groupInfo
            ?: throw IllegalStateException("Missing groupInfo in Oidb 0x1124_1 response")
        return FriendCategory(
            id = groupInfo.id,
            name = groupInfo.name,
            sortId = groupInfo.sortId,
        )
    }
}
