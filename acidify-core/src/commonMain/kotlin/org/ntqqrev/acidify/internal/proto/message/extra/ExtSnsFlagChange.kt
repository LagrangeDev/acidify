package org.ntqqrev.acidify.internal.proto.message.extra

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class ExtSnsFlagChange(
    @ProtoNumber(1) val body: Body = Body(),
) {
    @Serializable
    internal class Body(
        @ProtoNumber(2) val type: Int = 0,
        @ProtoNumber(20) val configuration: Configuration? = null,
    )

    @Serializable
    internal class Configuration(
        @ProtoNumber(1) val body: ConfigurationBody = ConfigurationBody(),
    ) {
        @Serializable
        internal class ConfigurationBody(
            @ProtoNumber(1) val uid: String = "",
            @ProtoNumber(2) val groupUin: Long? = null,
            @ProtoNumber(400) val info: ConfigurationInfo = ConfigurationInfo(),
        )
    }

    @Serializable
    internal class ConfigurationInfo(
        @ProtoNumber(1) val extSnsFlagKey: Int = 0,
        @ProtoNumber(2) val timestamp: ByteArray = byteArrayOf(),
    )
}
