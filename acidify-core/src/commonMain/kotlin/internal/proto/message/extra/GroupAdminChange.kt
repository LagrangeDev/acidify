package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.troop.bin_0x2c$Body
@Serializable
internal class GroupAdminChange(
    @ProtoNumber(1) val groupUin: Long = 0L,
    @ProtoNumber(2) val groupType: Long = 0L,
    @ProtoNumber(3) val opt: Long = 0L,
    @ProtoNumber(4) val body: MsgBody? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.troop.bin_0x2c$MsgBody
    @Serializable
    internal class MsgBody(
        @ProtoNumber(1) val unset: ResetAdmin? = null,
        @ProtoNumber(2) val set: ResetAdmin? = null,
        @ProtoNumber(3) val changeOwner: ChangeOwner? = null,
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.troop.bin_0x2c$ResetAdmin
        @Serializable
        internal class ResetAdmin(
            @ProtoNumber(1) val targetUid: String = "",
            @ProtoNumber(2) val uinFlag: Long = 0L,
        )

        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.troop.bin_0x2c$ChangeOwner
        @Serializable
        internal class ChangeOwner(
            @ProtoNumber(1) val oldOwnerUid: Long = 0L,
            @ProtoNumber(2) val newOwnerUid: Long = 0L,
        )
    }
}
