package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class PullFriendCategoriesResp(
    @ProtoNumber(1) val categories: List<Category> = emptyList(),
) {
    @Serializable
    internal class Category(
        @ProtoNumber(1) val id: Long = 0L,
        @ProtoNumber(2) val name: String = "",
        @ProtoNumber(3) val sortId: Long = 0L,
    )
}
