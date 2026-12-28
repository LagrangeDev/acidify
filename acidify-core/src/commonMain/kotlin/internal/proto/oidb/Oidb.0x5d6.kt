package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x5d6.oidb_0x5d6$SnsUpdateItem
@Serializable
internal class SnsUpdateItem(
    @ProtoNumber(1) val updateSnsType: Int = 0,
    @ProtoNumber(2) val value: ByteArray? = null,
    @ProtoNumber(3) val valueOffset: Int? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x5d6.oidb_0x5d6$ReqBody
@Serializable
internal class SetFriendPinReq(
    @ProtoNumber(1) val seq: Int = 0,
    @ProtoNumber(2) val info: List<SnsUpdateBuffer> = emptyList(),
    @ProtoNumber(3) val domain: Int = 0,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x5d6.oidb_0x5d6$SnsUpateBuffer
    @Serializable
    internal class SnsUpdateBuffer(
        @ProtoNumber(1) val friendUid: String = "",
        @ProtoNumber(400) val updateItems: List<SnsUpdateItem> = emptyList(),
        @ProtoNumber(401) val idList: List<Int> = emptyList(),
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x5d6.oidb_0x5d6$ReqBody
@Serializable
internal class SetGroupPinReq(
    @ProtoNumber(1) val seq: Int = 0,
    @ProtoNumber(2) val info: List<SnsUpdateBuffer> = emptyList(),
    @ProtoNumber(3) val domain: Int = 0,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x5d6.oidb_0x5d6$SnsUpateBuffer
    @Serializable
    internal class SnsUpdateBuffer(
        @ProtoNumber(2) val groupUin: Long = 0L,
        @ProtoNumber(400) val updateItems: List<SnsUpdateItem> = emptyList(),
        @ProtoNumber(401) val idList: List<Int> = emptyList(),
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x5d6.oidb_0x5d6$ReqBody
@Serializable
internal class SetFriendDoNotDisturbReq(
    @ProtoNumber(1) val seq: Int = 0,
    @ProtoNumber(2) val info: List<SnsUpdateBuffer> = emptyList(),
    @ProtoNumber(3) val domain: Int = 0,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x5d6.oidb_0x5d6$SnsUpateBuffer
    @Serializable
    internal class SnsUpdateBuffer(
        @ProtoNumber(1) val friendUid: String = "",
        @ProtoNumber(400) val updateItems: List<SnsUpdateItem> = emptyList(),
        @ProtoNumber(401) val idList: List<Int> = emptyList(),
    )
}
