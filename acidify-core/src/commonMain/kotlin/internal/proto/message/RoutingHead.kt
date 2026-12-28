package org.ntqqrev.acidify.internal.proto.message

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.nt_msg_common$RoutingHead
@Serializable
internal class RoutingHead(
    @ProtoNumber(1) val fromUin: Long = 0L,
    @ProtoNumber(2) val fromUid: String = "",
    @ProtoNumber(3) val fromAppId: Int = 0,
    @ProtoNumber(4) val fromInstId: Int = 0,
    @ProtoNumber(5) val toUin: Long = 0L,
    @ProtoNumber(6) val toUid: String = "",
    @ProtoNumber(7) val commonC2C: CommonC2C? = null,
    @ProtoNumber(8) val group: Group? = null,
) {
    @Serializable
    internal class CommonC2C(
        @ProtoNumber(1) val c2CType: Int = 0,
        @ProtoNumber(2) val serviceType: Int = 0,
        @ProtoNumber(3) val sig: ByteArray = byteArrayOf(),
        @ProtoNumber(4) val fromTinyId: Long = 0L,
        @ProtoNumber(5) val toTinyId: Long = 0L,
        @ProtoNumber(6) val name: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.msg.nt_msg_common$Group
    @Serializable
    internal class Group(
        @ProtoNumber(1) val groupCode: Long = 0L,
        @ProtoNumber(2) val groupType: Int = 0,
        @ProtoNumber(3) val groupInfoSeq: Long = 0L,
        @ProtoNumber(4) val groupCard: String = "",
        @ProtoNumber(5) val groupCardType: Int = 0,
        @ProtoNumber(6) val groupLevel: Int = 0,
        @ProtoNumber(7) val groupName: String = "",
        @ProtoNumber(8) val extGroupKeyInfo: ByteArray = byteArrayOf(),
        @ProtoNumber(9) val msgFlag: Int = 0,
    )
}
