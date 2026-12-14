package org.ntqqrev.acidify.internal.proto.oidb

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class FetchPtloginCipherReq(
    @ProtoNumber(1) val flag: Int,
)

@Serializable
internal class FetchPtloginCipherResp(
    @ProtoNumber(1) val flag: Int = 0,
    @ProtoNumber(9) val aesKey: ByteArray = ByteArray(0),
    @ProtoNumber(10) val cipherTicket: ByteArray = ByteArray(0),
)
