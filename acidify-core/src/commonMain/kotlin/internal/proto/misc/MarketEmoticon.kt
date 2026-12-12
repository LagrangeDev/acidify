package org.ntqqrev.acidify.internal.proto.misc

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoIntegerType
import kotlinx.serialization.protobuf.ProtoNumber
import kotlinx.serialization.protobuf.ProtoType

@Serializable
internal class MarketEmoticonRequest(
    @ProtoNumber(1) val subCmd: Int = 0,
    @ProtoNumber(2) val uin: Long = 0L,
    @ProtoNumber(4) val fetchTabReq: Cmd0x2ReqFetchTab? = null,
    @ProtoNumber(5) val fetchKeyReq: Cmd0x3ReqFetch? = null,
    @ProtoNumber(6) val platId: Int = 0,
    @ProtoNumber(7) val appVersion: String = "",
    @ProtoNumber(20) val businessId: Int = 0,
) {
    @Serializable
    internal class Cmd0x2ReqFetchTab(
        @ProtoNumber(1) val timeStamp: Int,
        @ProtoNumber(2) val segmentFlag: Int,
    )

    @Serializable
    internal class Cmd0x3ReqFetch(
        @ProtoNumber(1) val tabId: Int,
        @ProtoNumber(2) val ids: List<ByteArray> = emptyList(),
        @ProtoNumber(3) val strIds: List<String> = emptyList(),
    )
}

@Serializable
internal class MarketEmoticonResponse(
    @ProtoNumber(1) val subCmd: Int = 0,
    @ProtoNumber(2) val result: Int = 0,
    @ProtoNumber(4) val fetchTabRsp: Cmd0x2RspFetchTab = Cmd0x2RspFetchTab(),
    @ProtoNumber(5) val fetchKeyRsp: Cmd0x3RspFetch = Cmd0x3RspFetch(),
    @ProtoNumber(20) val businessId: Int = 0,
) {
    @Serializable
    internal class Cmd0x2RspFetchTab(
        @ProtoNumber(1) @ProtoType(ProtoIntegerType.FIXED) val timeStamp: Int = 0,
        @ProtoNumber(2) val segmentFlag: Int = -1,
        @ProtoNumber(3) val ordinaryTabs: List<TabInfo> = emptyList(),
        @ProtoNumber(4) val magicTabs: List<TabInfo> = emptyList(),
        @ProtoNumber(5) val smallTabs: List<TabInfo> = emptyList(),
        @ProtoNumber(6) val tabIds: List<Int> = emptyList(),
        @ProtoNumber(7) val emojiNewTabs: List<NewTabInfo> = emptyList(),
    )

    @Serializable
    internal class TabInfo(
        @ProtoNumber(1) val tabId: Int = 0,
        @ProtoNumber(2) @ProtoType(ProtoIntegerType.FIXED) val expireTime: Int = 0,
        @ProtoNumber(3) val flags: Int = 0,
        @ProtoNumber(4) val wordingId: Int = 0,
        @ProtoNumber(5) val tabType: Int = 0,
        @ProtoNumber(6) val tabName: String = "",
    )

    @Serializable
    internal class NewTabInfo(
        @ProtoNumber(1) val tabId: Int = 0,
        @ProtoNumber(2) @ProtoType(ProtoIntegerType.FIXED) val expireTime: Int = 0,
        @ProtoNumber(3) val flags: Int = 0,
        @ProtoNumber(4) val wordingId: Int = 0,
        @ProtoNumber(5) val tabType: Int = 0,
        @ProtoNumber(6) val tabName: String = "",
        @ProtoNumber(7) val isHide: Boolean = false,
    )

    @Serializable
    internal class Cmd0x3RspFetch(
        @ProtoNumber(1) val keys: List<String> = emptyList(),
    )
}
