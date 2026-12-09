package org.ntqqrev.acidify.internal.proto.message.action

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import org.ntqqrev.acidify.internal.proto.message.CommonMessage
import org.ntqqrev.acidify.internal.proto.system.InfoSyncPush

@Serializable
internal class SsoSyncGroupMsgReq(
    @ProtoNumber(1) val items: List<Item>,
    @ProtoNumber(2) val reqRandom: Int,
    @ProtoNumber(3) val syncSource: Int,
) {
    @Serializable
    internal class Item(
        @ProtoNumber(1) val groupCode: Long,
        @ProtoNumber(2) val beginSeq: Long,
        @ProtoNumber(3) val endSeq: Long,
    )
}

@Serializable
internal class SsoSyncGroupMsgResp(
    @ProtoNumber(1) val result: Int = 0,
    @ProtoNumber(2) val errMsg: String = "",
    @ProtoNumber(3) val rspRandom: Int = 0,
)

@Serializable
internal class GroupMsgPush(
    @ProtoNumber(1) val pushFlag: Int = 0,
    @ProtoNumber(2) val pushRandom: Int = 0,
    @ProtoNumber(3) val items: List<InfoSyncPush.GroupMsgItem> = emptyList(),
)

@Serializable
internal class SsoBatchGetC2cMsgReq(
    @ProtoNumber(1) val items: List<Item>,
    @ProtoNumber(2) val reqRandom: Int,
) {
    @Serializable
    internal class Item(
        @ProtoNumber(2) val peerUid: String,
        @ProtoNumber(3) val beginSeq: Long,
        @ProtoNumber(4) val endSeq: Long,
    )
}

@Serializable
internal class SsoBatchGetC2cMsgResp(
    @ProtoNumber(1) val result: Int = 0,
    @ProtoNumber(2) val errMsg: String = "",
    @ProtoNumber(3) val rspRandom: Int = 0,
)

@Serializable
internal class C2cMsgPush(
    @ProtoNumber(1) val pushFlag: Int = 0,
    @ProtoNumber(2) val pushRandom: Int = 0,
    @ProtoNumber(3) val items: List<Item> = emptyList(),
) {
    @Serializable
    internal class Item(
        @ProtoNumber(1) val result: Int = 0,
        @ProtoNumber(2) val errMsg: String = "",
        @ProtoNumber(4) val peerUid: String = "",
        @ProtoNumber(7) val messages: List<CommonMessage> = emptyList(),
    )
}
