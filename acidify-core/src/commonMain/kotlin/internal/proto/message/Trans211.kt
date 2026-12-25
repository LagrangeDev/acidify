package org.ntqqrev.acidify.internal.proto.message

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class Trans211(
    @ProtoNumber(1) val toUin: Long = 0L,
    @ProtoNumber(2) val ccCmd: Int = 0,
    @ProtoNumber(3) val instCtrl: InstCtrl? = null,
    @ProtoNumber(8) val uid: String = "",
) {
    @Serializable
    internal class InstCtrl(
        @ProtoNumber(1) val msgSendToInst: List<InstInfo> = emptyList(),
        @ProtoNumber(2) val msgExcludeInst: List<InstInfo> = emptyList(),
        @ProtoNumber(3) val fromInst: InstInfo? = null,
    )

    /**
     * Request-oriented `im_msg_head.InstInfo`.
     * Fields omit `= 0` defaults so proto2 zero values (e.g., `instId = 0` for Phone/Pad) are always encoded.
     */
    @Serializable
    internal class InstInfo(
        @ProtoNumber(1) val appId: Int,
        @ProtoNumber(2) val instId: Int,
        @ProtoNumber(3) val platform: Int,
    )
}
