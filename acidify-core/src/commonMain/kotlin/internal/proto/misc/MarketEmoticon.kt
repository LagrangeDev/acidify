package org.ntqqrev.acidify.internal.proto.misc

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoIntegerType
import kotlinx.serialization.protobuf.ProtoNumber
import kotlinx.serialization.protobuf.ProtoType

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.pb.emosm.EmosmPb$ReqBody
@Serializable
internal class MarketEmoticonRequest(
    @ProtoNumber(1) val subCmd: Int = 0,
    @ProtoNumber(2) val uin: Long = 0L,
    @ProtoNumber(4) val fetchTabReq: SubCmd0x2ReqFetchTab? = null,
    @ProtoNumber(5) val fetchKeyReq: SubCmd0x3ReqFetchBq? = null,
    @ProtoNumber(6) val platId: Int = 0,
    @ProtoNumber(7) val appVersion: String = "",
    @ProtoNumber(20) val businessId: Int = 0,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: com.tencent.pb.emosm.EmosmPb$SubCmd0x2ReqFetchTab
    @Serializable
    internal class SubCmd0x2ReqFetchTab(
        @ProtoNumber(1) @ProtoType(ProtoIntegerType.FIXED) val timeStamp: Int,
        @ProtoNumber(2) val segmentFlag: Int,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: com.tencent.pb.emosm.EmosmPb$SubCmd0x3ReqFetchBq
    @Serializable
    internal class SubCmd0x3ReqFetchBq(
        @ProtoNumber(1) val tabId: Int,
        @ProtoNumber(2) val ids: List<ByteArray> = emptyList(),
        @ProtoNumber(3) val strIds: List<String> = emptyList(),
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.pb.emosm.EmosmPb$RspBody
@Serializable
internal class MarketEmoticonResponse(
    @ProtoNumber(1) val subCmd: Int = 0,
    @ProtoNumber(2) val result: Int = 0,
    @ProtoNumber(4) val fetchTabRsp: SubCmd0x2RspFetchTab = SubCmd0x2RspFetchTab(),
    @ProtoNumber(5) val fetchKeyRsp: SubCmd0x3RspFetchBq = SubCmd0x3RspFetchBq(),
    @ProtoNumber(20) val businessId: Int = 0,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: com.tencent.pb.emosm.EmosmPb$SubCmd0x2RspFetchTab
    @Serializable
    internal class SubCmd0x2RspFetchTab(
        @ProtoNumber(1) @ProtoType(ProtoIntegerType.FIXED) val timeStamp: Int = 0,
        @ProtoNumber(2) val segmentFlag: Int = -1,
        @ProtoNumber(3) val ordinaryTabs: List<TabInfo> = emptyList(),
        @ProtoNumber(4) val magicTabs: List<TabInfo> = emptyList(),
        @ProtoNumber(5) val smallTabs: List<TabInfo> = emptyList(),
        @ProtoNumber(6) val tabIds: List<Int> = emptyList(),
        @ProtoNumber(7) val emojiNewTabs: List<TabInfo> = emptyList(),
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: com.tencent.pb.emosm.EmosmPb$SubCmd0x2RspFetchTab$TabInfo
    @Serializable
    internal class TabInfo(
        @ProtoNumber(1) val tabId: Int = 0,
        @ProtoNumber(2) @ProtoType(ProtoIntegerType.FIXED) val expireTime: Int = 0,
        @ProtoNumber(3) val flags: Int = 0,
        @ProtoNumber(4) val wordingId: Int = 0,
        @ProtoNumber(5) val tabType: Int = 0,
        @ProtoNumber(6) val tabName: String = "",
        @ProtoNumber(7) val isHide: Boolean = false,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: com.tencent.pb.emosm.EmosmPb$SubCmd0x3RspFetchBq
    @Serializable
    internal class SubCmd0x3RspFetchBq(
        @ProtoNumber(1) val keys: List<String> = emptyList(),
    )
}
