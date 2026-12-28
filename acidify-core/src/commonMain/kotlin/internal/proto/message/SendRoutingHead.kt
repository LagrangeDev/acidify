package org.ntqqrev.acidify.internal.proto.message

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: msf.msgsvc.msg_svc$RoutingHead
@Serializable
internal class SendRoutingHead(
    @ProtoNumber(1) val c2c: C2C? = null,
    @ProtoNumber(2) val group: Grp? = null,
    @ProtoNumber(3) val grpTmp: GrpTmp? = null,
    @ProtoNumber(15) val trans211: Trans211? = null,
    @ProtoNumber(22) val commTmp: CommTmp? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: msf.msgsvc.msg_svc$C2C
    @Serializable
    internal class C2C(
        @ProtoNumber(1) val peerUin: Long = 0L,
        @ProtoNumber(2) val peerUid: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: msf.msgsvc.msg_svc$Grp
    @Serializable
    internal class Grp(
        @ProtoNumber(1) val groupUin: Long = 0L,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: msf.msgsvc.msg_svc$GrpTmp
    @Serializable
    internal class GrpTmp(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val toUin: Long = 0L,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: msf.msgsvc.msg_svc$CommTmp
    @Serializable
    internal class CommTmp(
        @ProtoNumber(1) val toUin: Long = 0L,
        @ProtoNumber(2) val c2cType: Int? = null,
        @ProtoNumber(3) val svrType: Int? = null,
        @ProtoNumber(4) val sig: ByteArray? = null,
        @ProtoNumber(5) val reserved: ByteArray? = null,
    )
}
