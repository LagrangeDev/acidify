package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class FriendReadNotify(
    @ProtoNumber(1) val uinPairReadInfos: List<UinPairReadInfo> = emptyList(),
) {
    @Serializable
    internal class UinPairReadInfo(
        @ProtoNumber(1) val peerUid: String = "",
        @ProtoNumber(2) val lastReadTime: Long = 0L,
        @ProtoNumber(9) val aioType: Int = 0,
        @ProtoNumber(11) val toTinyId: Long = 0L,
        @ProtoNumber(20) val lastReadSeq: Long = 0L,
        @ProtoNumber(21) val fromTinyId: Long = 0L,
    )
}
