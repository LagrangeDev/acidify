package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.oidb_sso$OIDBSSOPkg
@Serializable
internal class Oidb(
    @ProtoNumber(1) val command: Int = 0,
    @ProtoNumber(2) val service: Int = 0,
    @ProtoNumber(3) val result: Int = 0,
    @ProtoNumber(4) val body: ByteArray = byteArrayOf(),
    @ProtoNumber(5) val message: String = "",
    @ProtoNumber(6) val clientVersion: String? = null,
    @ProtoNumber(11) val trpcTransInfo: Map<String, String> = emptyMap(),
    @ProtoNumber(12) val reserved: Boolean = false,
)
