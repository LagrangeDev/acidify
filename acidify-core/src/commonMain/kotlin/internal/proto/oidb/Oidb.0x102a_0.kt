package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.pskey.oidb.cmd0x102a.oidb_cmd0x102a$GetPSkeyRequest
@Serializable
internal class FetchPsKeyReq(
    @ProtoNumber(1) val domains: List<String> = emptyList(),
    @ProtoNumber(2) val flag: Int? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.pskey.oidb.cmd0x102a.oidb_cmd0x102a$GetPSkeyResponse
@Serializable
internal class FetchPsKeyResp(
    @ProtoNumber(1) val psKeyEntries: Map<String, String> = emptyMap(),
)
