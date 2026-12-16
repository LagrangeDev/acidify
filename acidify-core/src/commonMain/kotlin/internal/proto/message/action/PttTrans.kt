package org.ntqqrev.acidify.internal.proto.message.action

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class PttTransReq(
    @ProtoNumber(1) val type: Int,
    @ProtoNumber(2) val group: Group? = null,
    @ProtoNumber(3) val c2c: C2C? = null,
) {
    @Serializable
    class Group(
        @ProtoNumber(1) val msgId: Long,
        @ProtoNumber(2) val senderUin: Long,
        @ProtoNumber(3) val groupUin: Long,
        @ProtoNumber(4) val fileId: Int = 0,
        @ProtoNumber(5) val md5: String,
        @ProtoNumber(6) val duration: Int,
        @ProtoNumber(7) val size: Long,
        @ProtoNumber(8) val format: Int,
        @ProtoNumber(9) val uuid: String,
    )

    @Serializable
    class C2C(
        @ProtoNumber(1) val msgId: Long,
        @ProtoNumber(2) val senderUin: Long,
        @ProtoNumber(3) val receiverUin: Long,
        @ProtoNumber(4) val uuid: String,
        @ProtoNumber(5) val duration: Int,
        @ProtoNumber(6) val size: Long,
        @ProtoNumber(7) val format: Int,
        @ProtoNumber(9) val md5: String,
    )
}

@Serializable
internal class PttTransResp(
    @ProtoNumber(2) val group: Group? = null,
    @ProtoNumber(3) val c2c: C2C? = null,
) {
    @Serializable
    class Group(
        @ProtoNumber(2) val errorCode: Int = 0,
        @ProtoNumber(9) val text: String = "",
    )

    @Serializable
    class C2C(
        @ProtoNumber(2) val errorCode: Int = 0,
        @ProtoNumber(8) val text: String = "",
    )
}

@Serializable
internal class PttTransPush(
    @ProtoNumber(2) val item: Item? = null,
) {
    @Serializable
    class Item(
        @ProtoNumber(1) val msgId: Long = 0L,
        @ProtoNumber(8) val text: String = "",
        @ProtoNumber(9) val senderUin: Long = 0L,
        @ProtoNumber(13) val uuid: String = "",
    )
}
