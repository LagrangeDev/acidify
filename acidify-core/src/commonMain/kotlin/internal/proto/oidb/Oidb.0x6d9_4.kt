package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0x6d9.oidb_0x6d9$ReqBody
@Serializable
internal class Oidb0x6D9Req(
    @ProtoNumber(1) val persistBody: TransFileReqBody? = null,
    @ProtoNumber(5) val broadcastBody: FeedsReqBody? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d9.oidb_0x6d9$TransFileReqBody
    @Serializable
    class TransFileReqBody(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val appId: Int? = null,
        @ProtoNumber(3) val busiType: Int = 0,
        @ProtoNumber(4) val fileId: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0x6d9.oidb_0x6d9$FeedsReqBody
    @Serializable
    class FeedsReqBody(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val appId: Int = 0,
        @ProtoNumber(3) val info: List<FeedsInfo> = emptyList(),
        @ProtoNumber(4) val multiSendSeq: Int? = null,
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.cs.group_file_common.group_file_common$FeedsInfo
        @Serializable
        internal class FeedsInfo(
            @ProtoNumber(1) val busiType: Int = 0,
            @ProtoNumber(2) val fileId: String = "",
            @ProtoNumber(3) val msgRandom: Int = 0,
            @ProtoNumber(4) val ext: ByteArray? = null,
            @ProtoNumber(5) val feedFlag: Int = 0,
            @ProtoNumber(7) val downloadUrl: String? = null,
            @ProtoNumber(8) val fileFromScene: Int? = null,
        )
    }
}
