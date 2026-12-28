package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.obj_msg$ObjMsg
@Serializable
internal class GroupFileExtra(
    @ProtoNumber(1) val msgType: Int = 0,
    @ProtoNumber(2) val fileName: String = "",
    @ProtoNumber(3) val display: List<String> = emptyList(),
    @ProtoNumber(7) val inner: List<MsgContentInfo> = emptyList(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.msg.obj_msg$MsgContentInfo
    @Serializable
    internal class MsgContentInfo(
        @ProtoNumber(2) val info: MsgFile = MsgFile(),
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.msg.obj_msg$MsgContentInfo$MsgFile
        @Serializable
        internal class MsgFile(
            @ProtoNumber(1) val busId: Int = 0,
            @ProtoNumber(2) val fileId: String = "",
            @ProtoNumber(3) val fileSize: Long = 0L,
            @ProtoNumber(4) val fileName: String = "",
            @ProtoNumber(5) val expireTime: Long = 0L,
            @ProtoNumber(6) val fileSha1: ByteArray = byteArrayOf(),
            @ProtoNumber(7) val extInfoJson: String = "",
            @ProtoNumber(8) val fileMd5: ByteArray = byteArrayOf(),
        )
    }
}
