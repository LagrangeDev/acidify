package org.ntqqrev.acidify.internal.proto.system

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.msf.service.protocol.pb.SSOReserveField$SsoSecureInfo
@Serializable
internal class SsoSecureInfo(
    @ProtoNumber(1) val sign: ByteArray = byteArrayOf(),
    @ProtoNumber(2) val token: ByteArray = byteArrayOf(),
    @ProtoNumber(3) val extra: ByteArray = byteArrayOf(),
)
