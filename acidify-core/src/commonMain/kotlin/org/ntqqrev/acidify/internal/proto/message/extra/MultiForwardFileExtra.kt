package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

/**
 * 合并转发中文件扩展字段的外层包装结构：
 * - 在离线/私聊文件场景下位于 `PrivateFileExtra`（`SubMsgType0x4.MsgBody`）的 field 6；
 * - 在群文件场景下经 Base64 编码后存放于 `GroupFileExtra.Inner.Info.extInfoJson`（field 7）的 JSON `"ExtInfo"` 键中。
 */
@Serializable
internal class MultiForwardFileExtraWrapper(
    @ProtoNumber(2) val fileExt: MultiForwardFileExt? = null,
)

/**
 * 新版 NTQQ 合并转发文件消息的扩展元数据（对应 `FileMsgCodec::ParseMultiforwardMsg`）。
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
