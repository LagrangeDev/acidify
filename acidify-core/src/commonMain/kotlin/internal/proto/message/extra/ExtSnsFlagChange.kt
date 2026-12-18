package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class ExtSnsFlagChange(
    @ProtoNumber(1) val bodies: List<Body> = emptyList(),
) {
    @Serializable
    internal class Body(
        @ProtoNumber(2) val type: Int = 0,
        @ProtoNumber(14) val delFriend: DelFriend? = null,
        @ProtoNumber(20) val configuration: Configuration? = null,
    )

    @Serializable
    internal class DelFriend(
        @ProtoNumber(1) val uids: List<String> = emptyList(),
    )

    @Serializable
    internal class Configuration(
        @ProtoNumber(1) val bodies: List<ConfigurationBody> = emptyList(),
    ) {
        @Serializable
        internal class ConfigurationBody(
            @ProtoNumber(1) val uid: String = "",
            @ProtoNumber(2) val groupUin: Long? = null,
            @ProtoNumber(3) val result: Int = 0,
            @ProtoNumber(400) val infos: List<ConfigurationInfo> = emptyList(),
        )
    }

    @Serializable
    internal class ConfigurationInfo(
        @ProtoNumber(1) val extSnsFlagKey: Int = 0,
        @ProtoNumber(2) val value: ByteArray = byteArrayOf(),
    )
}
