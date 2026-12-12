package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class SetGroupMsgMaskReq(
    @ProtoNumber(1) val groups: List<Group> = emptyList(),
) {
    @Serializable
    internal class Group(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val settings: List<Setting> = emptyList(),
        @ProtoNumber(3) val field3: Int = 0,
        @ProtoNumber(4) val clientType: Int = 0,
    ) {
        @Serializable
        internal class Setting(
            @ProtoNumber(1) val uid: String = "",
            @ProtoNumber(4) val msgMask: Int = 0,
        )
    }
}

@Serializable
internal class SetGroupMsgMaskResp(
    @ProtoNumber(1) val groups: List<Group> = emptyList(),
) {
    @Serializable
    internal class Group(
        @ProtoNumber(1) val groupUin: Long = 0L,
        @ProtoNumber(2) val result: Int = 0,
        @ProtoNumber(3) val message: String = "",
    )
}
