package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class UpdateFriendCategoriesReq(
    @ProtoNumber(1) val items: List<Item>,
) {
    @Serializable
    internal class Item(
        @ProtoNumber(1) val id: Long,
        @ProtoNumber(2) val name: String? = null,
        @ProtoNumber(3) val sortId: Long? = null,
    )
}
