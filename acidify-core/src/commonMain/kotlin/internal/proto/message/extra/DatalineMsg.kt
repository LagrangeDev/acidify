package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoIntegerType
import kotlinx.serialization.protobuf.ProtoNumber
import kotlinx.serialization.protobuf.ProtoType

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.s2c.msgtype0x211.submsgtype0x7.SubMsgType0x7$MsgBody
@Serializable
internal class DatalineMsgBody(
    @ProtoNumber(1) val subCmd: Int = 0,
    @ProtoNumber(2) val msgHeader: MsgHeader? = null,
    @ProtoNumber(3) val ftnNotifies: List<FtnNotify> = emptyList(),
    @ProtoNumber(4) val nfcNotifies: List<NfcNotify> = emptyList(),
    @ProtoNumber(5) val fileControls: List<ByteArray> = emptyList(),
    @ProtoNumber(6) val genericSubCmd: GenericSubCmd? = null,
    @ProtoNumber(9) val ftnThumbNotifies: List<FtnNotify> = emptyList(),
    @ProtoNumber(10) val nfcThumbNotifies: List<NfcNotify> = emptyList(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x211.submsgtype0x7.SubMsgType0x7$MsgBody$MsgHeader
    @Serializable
    internal class MsgHeader(
        @ProtoNumber(1) val srcAppId: Int = 0,
        @ProtoNumber(2) val srcInstId: Int = 0,
        @ProtoNumber(3) val dstAppId: Int = 0,
        @ProtoNumber(4) val dstInstId: Int = 0,
        @ProtoNumber(5) val dstUin: Long = 0L,
        @ProtoNumber(6) val srcUin: Long = 0L,
        @ProtoNumber(9) val srcTerType: Int = 0,
        @ProtoNumber(10) val dstTerType: Int = 0,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x211.submsgtype0x7.SubMsgType0x7$MsgBody$ActionInfo
    @Serializable
    internal class ActionInfo(
        @ProtoNumber(1) val serviceName: String = "",
        @ProtoNumber(2) val buf: ByteArray = byteArrayOf(),
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x211.submsgtype0x7.SubMsgType0x7$MsgBody$FTNNotify
    @Serializable
    internal class FtnNotify(
        @ProtoNumber(1) val sessionId: Long = 0L,
        @ProtoNumber(2) val fileName: String = "",
        @ProtoNumber(3) val fileIndex: String = "",
        @ProtoNumber(4) val fileMd5: ByteArray = byteArrayOf(),
        @ProtoNumber(5) val fileKey: ByteArray = byteArrayOf(),
        @ProtoNumber(6) val fileLen: Long = 0L,
        @ProtoNumber(7) val originFileMd5: ByteArray = byteArrayOf(),
        @ProtoNumber(8) val originFileType: Int = 0,
        @ProtoNumber(9) val groupId: Int = 0,
        @ProtoNumber(10) val groupSize: Int = 0,
        @ProtoNumber(11) val groupCurIndex: Int = 0,
        @ProtoNumber(20) val actionInfo: ActionInfo? = null,
        @ProtoNumber(21) val batchId: Int = 0,
        @ProtoNumber(22) val groupFlag: Int = 0,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x211.submsgtype0x7.SubMsgType0x7$MsgBody$NFCNotify
    @Serializable
    internal class NfcNotify(
        @ProtoNumber(1) val sessionId: Long = 0L,
        @ProtoNumber(2) val fileName: String = "",
        @ProtoNumber(3) val fileMd5: ByteArray = byteArrayOf(),
        @ProtoType(ProtoIntegerType.FIXED)
        @ProtoNumber(4) val fixed32Ip: Int = 0,
        @ProtoNumber(5) val port: Int = 0,
        @ProtoNumber(6) val urlNotify: ByteArray = byteArrayOf(),
        @ProtoNumber(7) val tokenKey: ByteArray = byteArrayOf(),
        @ProtoNumber(8) val fileLen: Long = 0L,
        @ProtoNumber(9) val originFileMd5: ByteArray = byteArrayOf(),
        @ProtoNumber(10) val originFileType: Int = 0,
        @ProtoNumber(11) val groupId: Int = 0,
        @ProtoNumber(12) val groupSize: Int = 0,
        @ProtoNumber(13) val groupCurIndex: Int = 0,
        @ProtoNumber(20) val actionInfo: ActionInfo? = null,
        @ProtoNumber(21) val batchId: Int = 0,
        @ProtoNumber(22) val groupFlag: Int = 0,
        @ProtoNumber(23) val fileAssist: Boolean = false,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x211.submsgtype0x7.SubMsgType0x7$MsgBody$GenericSubCmd
    @Serializable
    internal class GenericSubCmd(
        @ProtoNumber(1) val sessionId: Long = 0L,
        @ProtoNumber(2) val size: Int = 0,
        @ProtoNumber(3) val index: Int = 0,
        @ProtoNumber(4) val type: Int = 0,
        @ProtoNumber(5) val textMsg: QQDataTextMsg? = null,
        @ProtoNumber(6) val supportAuth: Int = 0,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x211.submsgtype0x7.SubMsgType0x7$MsgBody$GenericSubCmd$QQDataTextMsg
    @Serializable
    internal class QQDataTextMsg(
        @ProtoNumber(1) val items: List<MsgItem> = emptyList(),
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.s2c.msgtype0x211.submsgtype0x7.SubMsgType0x7$MsgBody$GenericSubCmd$QQDataTextMsg$MsgItem
        @Serializable
        internal class MsgItem(
            @ProtoNumber(1) val type: Int = 0,
            @ProtoNumber(2) val text: ByteArray = byteArrayOf(),
        )
    }
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.s2c.msgtype0x211.submsgtype0x7.SubMsgType0x7$MsgBody
@Serializable
internal class DatalineSendMsgBody(
    @ProtoNumber(1) val subCmd: Int,
    @ProtoNumber(2) val msgHeader: MsgHeader,
    @ProtoNumber(3) val ftnNotifies: List<FtnNotify> = emptyList(),
    @ProtoNumber(5) val fileControls: List<ByteArray> = emptyList(),
    @ProtoNumber(6) val genericSubCmd: GenericSubCmd? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x211.submsgtype0x7.SubMsgType0x7$MsgBody$MsgHeader
    @Serializable
    internal class MsgHeader(
        @ProtoNumber(1) val srcAppId: Int,
        @ProtoNumber(2) val srcInstId: Int,
        @ProtoNumber(3) val dstAppId: Int,
        @ProtoNumber(4) val dstInstId: Int,
        @ProtoNumber(5) val dstUin: Long? = null,
        @ProtoNumber(6) val srcUin: Long? = null,
        @ProtoNumber(9) val srcTerType: Int,
        @ProtoNumber(10) val dstTerType: Int,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x211.submsgtype0x7.SubMsgType0x7$MsgBody$GenericSubCmd
    @Serializable
    internal class GenericSubCmd(
        @ProtoNumber(1) val sessionId: Long,
        @ProtoNumber(2) val size: Int,
        @ProtoNumber(3) val index: Int,
        @ProtoNumber(4) val type: Int,
        @ProtoNumber(5) val textMsg: QQDataTextMsg,
        @ProtoNumber(6) val supportAuth: Int? = null,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x211.submsgtype0x7.SubMsgType0x7$MsgBody$GenericSubCmd$QQDataTextMsg
    @Serializable
    internal class QQDataTextMsg(
        @ProtoNumber(1) val items: List<MsgItem>,
    ) {
        // Verified against Android QQ version 9.5.0.44475, 2026-12-28
        // Upstream PB: tencent.im.s2c.msgtype0x211.submsgtype0x7.SubMsgType0x7$MsgBody$GenericSubCmd$QQDataTextMsg$MsgItem
        @Serializable
        internal class MsgItem(
            @ProtoNumber(1) val type: Int,
            @ProtoNumber(2) val text: ByteArray,
        )
    }

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.s2c.msgtype0x211.submsgtype0x7.SubMsgType0x7$MsgBody$FTNNotify
    @Serializable
    internal class FtnNotify(
        @ProtoNumber(1) val sessionId: Long,
        @ProtoNumber(2) val fileName: String,
        @ProtoNumber(3) val fileIndex: String,
        @ProtoNumber(4) val fileMd5: ByteArray,
        @ProtoNumber(5) val fileKey: ByteArray? = null,
        @ProtoNumber(6) val fileLen: Long,
        @ProtoNumber(7) val originFileMd5: ByteArray,
        @ProtoNumber(8) val originFileType: Int,
        @ProtoNumber(9) val groupId: Int? = null,
        @ProtoNumber(10) val groupSize: Int? = null,
        @ProtoNumber(11) val groupCurIndex: Int? = null,
        @ProtoNumber(20) val actionInfo: DatalineMsgBody.ActionInfo? = null,
        @ProtoNumber(21) val batchId: Int? = null,
    )
}
