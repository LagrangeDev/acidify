package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0xcde.oidb_cmd0xcde$ReqBody
@Serializable
internal class Oidb0xcdeReq(
    @ProtoNumber(1) val encryptReq: GetEncryptKeyReq? = null,
    @ProtoNumber(2) val decryptReq: GetDecryptKeyReq? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0xcde.oidb_cmd0xcde$GetEncrptkeyReq
    @Serializable
    internal class GetEncryptKeyReq(
        @ProtoNumber(10) val keyType: Int,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0xcde.oidb_cmd0xcde$GetDecryptKeyReq
    @Serializable
    internal class GetDecryptKeyReq(
        @ProtoNumber(1) val meta: ByteArray,
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: tencent.im.oidb.cmd0xcde.oidb_cmd0xcde$RspBody
@Serializable
internal class Oidb0xcdeResp(
    @ProtoNumber(1) val encryptResp: GetEncryptKeyRsp? = null,
    @ProtoNumber(2) val decryptResp: GetDecryptKeyRsp? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0xcde.oidb_cmd0xcde$GetEncryptKeyRsp
    @Serializable
    internal class GetEncryptKeyRsp(
        @ProtoNumber(1) val key: ByteArray = ByteArray(0),
        @ProtoNumber(2) val meta: ByteArray = ByteArray(0),
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: tencent.im.oidb.cmd0xcde.oidb_cmd0xcde$GetDecryptKeyRsp
    @Serializable
    internal class GetDecryptKeyRsp(
        @ProtoNumber(1) val key: ByteArray = ByteArray(0),
    )
}
