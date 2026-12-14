package org.ntqqrev.acidify.internal.service.friend

import org.ntqqrev.acidify.internal.proto.oidb.UpdateFriendCategoriesReq
import org.ntqqrev.acidify.internal.service.NoOutputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbEncode

internal object UpdateFriendCategories : NoOutputOidbService<UpdateFriendCategories.Req>(0x1126, 1) {
    class Req(
        val items: List<Item>,
    )

    class Item(
        val id: Int,
        val name: String? = null,
        val sortId: Int? = null,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray = UpdateFriendCategoriesReq(
        items = payload.items.map { item ->
            UpdateFriendCategoriesReq.Item(
                id = item.id.toUInt().toLong(),
                name = item.name?.takeIf { it.isNotEmpty() },
                sortId = item.sortId?.toUInt()?.toLong(),
            )
        },
    ).pbEncode()
}
