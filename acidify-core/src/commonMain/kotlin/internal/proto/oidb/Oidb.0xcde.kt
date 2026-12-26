package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class Oidb0xcdeReq(
    @ProtoNumber(1) val encryptReq: EncryptKeyReq? = null,
    @ProtoNumber(2) val decryptReq: DecryptKeyReq? = null,
) {
    @Serializable
    internal class EncryptKeyReq(
        @ProtoNumber(10) val keyType: Int,
    )

    @Serializable
    internal class DecryptKeyReq(
        @ProtoNumber(1) val meta: ByteArray,
    )
}

@Serializable
internal class Oidb0xcdeResp(
    @ProtoNumber(1) val encryptResp: EncryptKeyResp? = null,
    @ProtoNumber(2) val decryptResp: DecryptKeyResp? = null,
) {
    @Serializable
    internal class EncryptKeyResp(
        @ProtoNumber(1) val key: ByteArray = ByteArray(0),
        @ProtoNumber(2) val meta: ByteArray = ByteArray(0),
    )

    @Serializable
    internal class DecryptKeyResp(
        @ProtoNumber(1) val key: ByteArray = ByteArray(0),
    )
}
