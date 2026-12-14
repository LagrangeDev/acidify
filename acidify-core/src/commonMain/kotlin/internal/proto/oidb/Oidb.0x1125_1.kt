package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class DeleteFriendCategoryReq(
    @ProtoNumber(1) val id: Long,
)
