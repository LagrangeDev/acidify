package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class SetFriendCategoryReq(
    @ProtoNumber(1) val targetUid: String,
    @ProtoNumber(2) val categoryId: Int,
)
