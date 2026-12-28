package org.ntqqrev.acidify.internal.proto.system

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.msf.service.protocol.pb.SSOReserveField$ReserveFields
@Serializable
internal class SsoReservedFields(
    @ProtoNumber(11) val localeId: Int? = null,
    @ProtoNumber(12) val qimei: ByteArray? = null,
    @ProtoNumber(15) val trace: String = "",
    @ProtoNumber(16) val uid: String? = null,
    @ProtoNumber(21) val msgType: Int? = null,
    @ProtoNumber(24) val secureInfo: SsoSecureInfo? = null,
    @ProtoNumber(25) val secSigFlag: Int? = null,
    @ProtoNumber(26) val ntCoreVersion: Int? = null,
    @ProtoNumber(31) val rspTimestampMs: Long? = null,
)
