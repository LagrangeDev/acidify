package org.ntqqrev.acidify.internal.proto.system

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class KickNT(
    @ProtoNumber(1) val uin: Long = 0L,
    @ProtoNumber(2) val sameDevice: Int = 0,
    @ProtoNumber(3) val tip: String = "",
    @ProtoNumber(4) val title: String = "",
    @ProtoNumber(5) val appId: Int = 0,
    @ProtoNumber(6) val instanceId: Int = 0,
    @ProtoNumber(7) val kickedType: Int = 0,
    @ProtoNumber(8) val securityKickedType: Int = 0,
)
