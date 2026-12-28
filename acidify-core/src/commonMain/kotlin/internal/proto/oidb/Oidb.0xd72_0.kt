package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0xd72.oidb_cmd0xd72$ReqBody
@Serializable
internal class SetFilteredFriendRequestReq(
    @ProtoNumber(1) val selfUid: String = "",
    @ProtoNumber(2) val requestUid: String = "",
)
