package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class GroupReadNotify(
    @ProtoNumber(1) val groupUin: Long = 0L,
    @ProtoNumber(4) val readSeq: Long = 0L,
)
