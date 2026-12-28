package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.resv21.hummer_resv_21$ResvAttr
@Serializable
internal class MultiForwardFileExtraWrapper(
    @ProtoNumber(1) val fileImageInfo: FileImgInfo? = null,
    @ProtoNumber(2) val fileExt: MultiForwardFileExt? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.msg.resv21.hummer_resv_21$FileImgInfo
    @Serializable
    internal class FileImgInfo(
        @ProtoNumber(1) val fileWidth: Int = 0,
        @ProtoNumber(2) val fileHeight: Int = 0,
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.msg.resv21.hummer_resv_21$ForwardExtFileInfo
@Serializable
internal class MultiForwardFileExt(
    @ProtoNumber(1) val fileType: Int = 0,
    @ProtoNumber(2) val senderUin: Long = 0L,
    @ProtoNumber(3) val receiverUin: Long = 0L,
    @ProtoNumber(4) val fileUuid: String = "",
    @ProtoNumber(5) val fileName: String = "",
    @ProtoNumber(6) val fileSize: Long = 0L,
    @ProtoNumber(7) val fileSha: String = "",
    @ProtoNumber(8) val fileMd5: ByteArray = byteArrayOf(),
    @ProtoNumber(9) val expireTime: Long = 0L,
    @ProtoNumber(10) val picWidth: Int = 0,
    @ProtoNumber(11) val picHeight: Int = 0,
    @ProtoNumber(12) val videoDuration: Long = 0L,
    @ProtoNumber(13) val fileBizId: Int = 0,
    @ProtoNumber(14) val fileIdCrc: String = "",
    @ProtoNumber(15) val senderUid: String = "",
    @ProtoNumber(16) val peerUid: String = "",
)
