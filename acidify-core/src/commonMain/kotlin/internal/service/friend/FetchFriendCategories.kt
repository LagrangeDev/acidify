package org.ntqqrev.acidify.internal.service.friend

import org.ntqqrev.acidify.internal.proto.oidb.PullFriendCategoriesResp
import org.ntqqrev.acidify.internal.service.NoInputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.model.FriendCategory

internal object FetchFriendCategories : NoInputOidbService<List<FriendCategory>>(0x1121, 1) {
    override fun buildOidb(ctx: ServiceContext, payload: Unit): ByteArray = byteArrayOf()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): List<FriendCategory> =
        payload.pbDecode<PullFriendCategoriesResp>()
            .categories
            .map { category ->
                FriendCategory(
                    id = category.id.toInt(),
                    name = category.name,
                    sortId = category.sortId.toInt(),
                )
            }
            .sortedBy { it.sortId.toUInt() }
}
