package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoIntegerType
import kotlinx.serialization.protobuf.ProtoNumber
import kotlinx.serialization.protobuf.ProtoType

/**
 * `MsgType0x211_SubMsgType0x7.MsgBody` carried in `CommonMessage.messageBody.msgContent`
 * when `contentHead.type == 529 (0x211)` and `contentHead.c2CCommand == 7`.
 */
@Serializable
internal class DatalineMsgBody(
    @ProtoNumber(1) val subCmd: Int = 0,
    @ProtoNumber(2) val msgHeader: Header? = null,
    @ProtoNumber(3) val ftnNotifies: List<FtnNotify> = emptyList(),
    @ProtoNumber(4) val nfcNotifies: List<NfcNotify> = emptyList(),
    @ProtoNumber(6) val genericSubCmd: GenericSubCmd? = null,
) {
    @Serializable
    internal class Header(
        @ProtoNumber(1) val srcAppId: Int = 0,
        @ProtoNumber(2) val srcInstId: Int = 0,
        @ProtoNumber(3) val dstAppId: Int = 0,
        @ProtoNumber(4) val dstInstId: Int = 0,
        @ProtoNumber(9) val srcTerType: Int = 0,
        @ProtoNumber(10) val dstTerType: Int = 0,
    )

    @Serializable
    internal class ActionInfo(
        @ProtoNumber(1) val serviceName: String = "",
        @ProtoNumber(2) val buf: ByteArray = byteArrayOf(),
    )

    @Serializable
    internal class FtnNotify(
        @ProtoNumber(1) val sessionId: Long = 0L,
        @ProtoNumber(2) val fileName: String = "",
        @ProtoNumber(3) val fileIndex: String = "",
        @ProtoNumber(4) val fileMd5: ByteArray = byteArrayOf(),
        @ProtoNumber(5) val fileKey: ByteArray = byteArrayOf(),
        @ProtoNumber(6) val fileLen: Long = 0L,
        @ProtoNumber(9) val groupId: Int = 0,
        @ProtoNumber(10) val groupSize: Int = 0,
        @ProtoNumber(11) val groupCurIndex: Int = 0,
        @ProtoNumber(20) val actionInfo: ActionInfo? = null,
        @ProtoNumber(21) val batchId: Int = 0,
        @ProtoNumber(22) val groupFlag: Int = 0,
    )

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
        @ProtoNumber(11) val groupId: Int = 0,
        @ProtoNumber(12) val groupSize: Int = 0,
        @ProtoNumber(13) val groupCurIndex: Int = 0,
        @ProtoNumber(20) val actionInfo: ActionInfo? = null,
    )

    @Serializable
    internal class GenericSubCmd(
        @ProtoNumber(1) val sessionId: Long = 0L,
        @ProtoNumber(2) val size: Int = 0,
        @ProtoNumber(3) val index: Int = 0,
        @ProtoNumber(4) val type: Int = 0,
        @ProtoNumber(5) val textMsg: TextMsg? = null,
    )

    @Serializable
    internal class TextMsg(
        @ProtoNumber(1) val items: List<Item> = emptyList(),
    ) {
        @Serializable
        internal class Item(
            @ProtoNumber(1) val type: Int = 0,
            @ProtoNumber(2) val text: ByteArray = byteArrayOf(),
        )
    }
}

/**
 * Request-oriented `MsgType0x211_SubMsgType0x7.MsgBody` for outgoing Dataline messages.
 *
 * Non-optional numeric fields intentionally omit `= 0` defaults so proto2 zero values
 * (such as `dstInstId = 0`, `index = 0`, `originFileType = 0`) are always emitted on the wire.
 */
@Serializable
internal class DatalineSendMsgBody(
    @ProtoNumber(1) val subCmd: Int,
    @ProtoNumber(2) val msgHeader: Header,
    @ProtoNumber(3) val ftnNotifies: List<FtnNotify> = emptyList(),
    @ProtoNumber(6) val genericSubCmd: GenericSubCmd? = null,
) {
    @Serializable
    internal class Header(
        @ProtoNumber(1) val srcAppId: Int,
        @ProtoNumber(2) val srcInstId: Int,
        @ProtoNumber(3) val dstAppId: Int,
        @ProtoNumber(4) val dstInstId: Int,
        @ProtoNumber(9) val srcTerType: Int,
        @ProtoNumber(10) val dstTerType: Int,
    )

    @Serializable
    internal class GenericSubCmd(
        @ProtoNumber(1) val sessionId: Long,
        @ProtoNumber(2) val size: Int,
        @ProtoNumber(3) val index: Int,
        @ProtoNumber(4) val type: Int,
        @ProtoNumber(5) val textMsg: TextMsg,
    )

    @Serializable
    internal class TextMsg(
        @ProtoNumber(1) val items: List<Item>,
    ) {
        @Serializable
        internal class Item(
            @ProtoNumber(1) val type: Int,
            @ProtoNumber(2) val text: ByteArray,
        )
    }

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
    )
}
