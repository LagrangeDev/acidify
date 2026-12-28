package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.troop.bin_0x22$Body
@Serializable
internal class GroupMemberChange(
    @ProtoNumber(1) val groupUin: Long = 0L,
    @ProtoNumber(2) val groupType: Long = 0L,
    @ProtoNumber(3) val memberUid: String = "",
    @ProtoNumber(4) val type: Int = 0,
    @ProtoNumber(5) val operatorInfo: ByteArray? = null,
) {
    @Serializable
    internal class OperatorInfo(
        @ProtoNumber(1) val body: Body? = null,
    ) {
        @Serializable
        internal class Body(
            @ProtoNumber(1) val uid: String = "",
        )
    }
}
