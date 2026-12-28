package org.ntqqrev.acidify.internal.proto.message.action

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import org.ntqqrev.acidify.internal.proto.message.MessageBody
import org.ntqqrev.acidify.internal.proto.message.SendContentHead
import org.ntqqrev.acidify.internal.proto.message.SendRoutingHead

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: msf.msgsvc.msg_svc$PbSendMsgReq
@Serializable
internal class PbSendMsgReq(
    @ProtoNumber(1) val routingHead: SendRoutingHead = SendRoutingHead(),
    @ProtoNumber(2) val contentHead: SendContentHead = SendContentHead(),
    @ProtoNumber(3) val messageBody: MessageBody = MessageBody(),
    @ProtoNumber(4) val clientSequence: Long = 0L,
    @ProtoNumber(5) val random: Int = 0,
    @ProtoNumber(6) val syncCookie: ByteArray? = null,
    @ProtoNumber(8) val msgVia: Int? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: msf.msgsvc.msg_svc$PbSendMsgResp
@Serializable
internal class PbSendMsgResp(
    @ProtoNumber(1) val result: Int = 0,
    @ProtoNumber(2) val errMsg: String = "",
    @ProtoNumber(3) val sendTime: Long = 0L,
    @ProtoNumber(4) val svrBusyWaitTime: Int = 0,
    @ProtoNumber(6) val errType: Int = 0,
    @ProtoNumber(10) val msgInfoFlag: Int = 0,
    @ProtoNumber(11) val sequence: Long = 0L,
    @ProtoNumber(14) val clientSequence: Long = 0L,
)
