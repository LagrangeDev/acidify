package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.msf.service.protocol.pb.offlinepush$GroupMsgReadedNotify
@Serializable
internal class GroupReadNotify(
    @ProtoNumber(1) val groupUin: Long = 0L,
    @ProtoNumber(2) val opType: Long = 0L,
    @ProtoNumber(3) val memberSeq: Long = 0L,
    @ProtoNumber(4) val readSeq: Long = 0L,
)
