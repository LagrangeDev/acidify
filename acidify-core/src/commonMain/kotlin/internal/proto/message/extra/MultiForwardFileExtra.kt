package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

/**
 * Outer wrapper for file extension fields in multi-forward messages:
 * - For offline/private files, stored at field 6 of `PrivateFileExtra` (`SubMsgType0x4.MsgBody`);
 * - For group files, Base64-encoded under the `"ExtInfo"` JSON key in `GroupFileExtra.Inner.Info.extInfoJson` (field 7).
 */
@Serializable
internal class MultiForwardFileExtraWrapper(
    @ProtoNumber(2) val fileExt: MultiForwardFileExt? = null,
)

/**
 * Extended metadata for NTQQ multi-forward file messages (corresponds to `FileMsgCodec::ParseMultiforwardMsg`).
 */
@Serializable
internal class MultiForwardFileExt(
    @ProtoNumber(1) val fileType: Int = 0,
    @ProtoNumber(3) val groupCode: Long = 0L,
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
    @ProtoNumber(14) val fileSubId: String = "",
    @ProtoNumber(15) val senderUid: String = "",
    @ProtoNumber(16) val peerUid: String = "",
)
