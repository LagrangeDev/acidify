package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class GroupFileExtra(
    @ProtoNumber(1) val msgType: Int = 0,
    @ProtoNumber(2) val fileName: String = "",
    @ProtoNumber(3) val display: String = "",
    @ProtoNumber(7) val inner: List<Inner> = emptyList(),
) {
    @Serializable
    internal class Inner(
        @ProtoNumber(2) val info: Info = Info(),
    ) {
        @Serializable
        internal class Info(
            @ProtoNumber(1) val busId: Int = 0,
            @ProtoNumber(2) val fileId: String = "",
            @ProtoNumber(3) val fileSize: Long = 0L,
            @ProtoNumber(4) val fileName: String = "",
            @ProtoNumber(5) val expireTime: Long = 0L,
            @ProtoNumber(7) val extInfoJson: String = "",
            @ProtoNumber(8) val fileMd5: ByteArray = byteArrayOf(),
        )
    }
}
