package org.ntqqrev.acidify.internal.proto.message

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.nt_msg_common$Msg
@Serializable
internal class CommonMessage(
    @ProtoNumber(1) val routingHead: RoutingHead = RoutingHead(),
    @ProtoNumber(2) val contentHead: ContentHead = ContentHead(),
    @ProtoNumber(3) val messageBody: MessageBody = MessageBody(),
)
