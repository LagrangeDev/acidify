package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.hummer.servtype.hummer_commelem$MsgElemInfo_servtype38
@Serializable
internal class GroupReactionExtra(
    @ProtoNumber(1) val body: MsgCnt = MsgCnt(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.group_pro_proto.msg_responses_svr.MsgResponsesSvr$MsgCnt
    @Serializable
    internal class MsgCnt(
        @ProtoNumber(1) val header: MsgId = MsgId(),
        @ProtoNumber(2) val faceInfos: List<EmojiReaction> = emptyList(),
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.group_pro_proto.msg_responses_svr.MsgResponsesSvr$MsgId
        @Serializable
        internal class MsgId(
            @ProtoNumber(1) val msgVersion: Long = 0L,
            @ProtoNumber(2) val msgSeq: Long = 0L,
        )

        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.group_pro_proto.msg_responses_svr.MsgResponsesSvr$EmojiReaction
        @Serializable
        internal class EmojiReaction(
            @ProtoNumber(1) val faceId: String = "",
            @ProtoNumber(2) val type: Int = 0,
            @ProtoNumber(3) val count: Long = 0L,
            // Stored as Int instead of Boolean because kotlinx.serialization.protobuf rejects varints other than 0/1.
            @ProtoNumber(4) val isAdded: Int = 0,
        )
    }
}
