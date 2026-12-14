package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class AddFriendCategoryReq(
    @ProtoNumber(1) val name: String,
    @ProtoNumber(2) val sortId: Long,
)

@Serializable
internal class AddFriendCategoryResp(
    @ProtoNumber(1) val groupInfo: GroupInfo? = null,
) {
    @Serializable
    internal class GroupInfo(
        @ProtoNumber(1) val id: Int = 0,
        @ProtoNumber(2) val name: String = "",
        @ProtoNumber(3) val sortId: Int = 0,
    )
}
