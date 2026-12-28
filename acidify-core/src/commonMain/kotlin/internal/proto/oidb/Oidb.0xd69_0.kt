package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0xd69.oidb_cmd0xd69$ReqBody
@Serializable
internal class FetchFilteredFriendRequestsReq(
    @ProtoNumber(1) val cmdType: Int = 0,
    @ProtoNumber(2) val getListBody: FilteredRequestCount? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0xd69.oidb_cmd0xd69$GetListReqBody
@Serializable
internal class FilteredRequestCount(
    @ProtoNumber(1) val count: Int = 0,
    @ProtoNumber(2) val cookies: ByteArray? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0xd69.oidb_cmd0xd69$RspBody
@Serializable
internal class FetchFilteredFriendRequestsResp(
    @ProtoNumber(1) val cmdType: Int = 0,
    @ProtoNumber(2) val info: FilteredFriendRequestInfo = FilteredFriendRequestInfo(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0xd69.oidb_cmd0xd69$GetListRspBody
@Serializable
internal class FilteredFriendRequestInfo(
    @ProtoNumber(1) val requests: List<FilteredFriendRequestItem> = emptyList(),
    @ProtoNumber(2) val cookies: ByteArray = ByteArray(0),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0xd69.oidb_cmd0xd69$DoubtInfo
@Serializable
internal class FilteredFriendRequestItem(
    @ProtoNumber(1) val sourceUid: String = "",
    @ProtoNumber(2) val sourceNickname: String = "",
    @ProtoNumber(3) val age: Int = 0,
    @ProtoNumber(4) val sex: Int = 0,
    @ProtoNumber(5) val comment: String = "",
    @ProtoNumber(6) val source: String = "",
    @ProtoNumber(7) val warningInfo: String = "",
    @ProtoNumber(8) val timestamp: Long = 0L,
    @ProtoNumber(9) val groupUin: Long = 0L,
    @ProtoNumber(10) val commFriendNum: Int = 0,
    @ProtoNumber(17) val sourceFlag: Int = 0,
)
