package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoIntegerType
import kotlinx.serialization.protobuf.ProtoNumber
import kotlinx.serialization.protobuf.ProtoType

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x5cf.Oidb_0x5cf$ReqBody
@Serializable
internal class FetchFriendRequestsReq(
    @ProtoNumber(1) val version: Int = 0,
    @ProtoNumber(2) @ProtoType(ProtoIntegerType.FIXED) val sequence: Int? = null,
    @ProtoNumber(3) val type: Int = 0,
    @ProtoNumber(4) val selfUid: String = "",
    @ProtoNumber(5) val startIndex: Int = 0,
    @ProtoNumber(6) val reqNum: Int = 0,
    @ProtoNumber(8) val getFlag: Int = 0,
    @ProtoNumber(9) val startTime: Long = 0L,
    @ProtoNumber(11) val needUnreadUndecideNum: Int? = null,
    @ProtoNumber(12) val needCommFriend: Int = 0,
    @ProtoNumber(14) val needGroupUin: Int? = null,
    @ProtoNumber(22) val field22: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x5cf.Oidb_0x5cf$RspBody
@Serializable
internal class FetchFriendRequestsResp(
    @ProtoNumber(1) val version: Int = 0,
    @ProtoNumber(2) val result: Int = 0,
    @ProtoNumber(3) val info: FriendRequestInfo = FriendRequestInfo(),
    @ProtoNumber(4) val failedSys: FailedSys? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x5cf.Oidb_0x5cf$FailedSys
    @Serializable
    internal class FailedSys(
        @ProtoNumber(1) val msg: String = "",
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x5cf.Oidb_0x5cf$SuccessRead
@Serializable
internal class FriendRequestInfo(
    @ProtoNumber(2) val over: Int = 0,
    @ProtoNumber(3) val count: Int = 0,
    @ProtoNumber(6) val unreadCount: Int = 0,
    @ProtoNumber(7) val requests: List<FriendRequestItem> = emptyList(),
    @ProtoNumber(8) val updateTime: Long = 0L,
    @ProtoNumber(11) val unreadUndecideNum: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x5cf.Oidb_0x5cf$All
@Serializable
internal class FriendRequestItem(
    @ProtoNumber(1) val targetUid: String = "",
    @ProtoNumber(2) val sourceUid: String = "",
    @ProtoNumber(3) val state: Int = 0,
    @ProtoNumber(4) val timestamp: Long = 0L,
    @ProtoNumber(5) val comment: List<String> = emptyList(),
    @ProtoNumber(6) val source: String = "",
    @ProtoNumber(7) val sourceId: Int = 0,
    @ProtoNumber(8) val subSourceId: Int = 0,
    @ProtoNumber(10) val ackFlag: Int = 0,
    @ProtoNumber(11) val groupId: Int = 0,
    @ProtoNumber(14) val groupCode: Long = 0L,
    @ProtoNumber(16) val commFriendNum: Int = 0,
)
