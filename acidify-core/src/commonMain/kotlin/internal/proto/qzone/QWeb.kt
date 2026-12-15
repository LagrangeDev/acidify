package org.ntqqrev.acidify.internal.proto.qzone

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
internal class QWebReq(
    @ProtoNumber(1) val seq: Long,
    @ProtoNumber(2) val qua: String,
    @ProtoNumber(4) val busiBuff: ByteArray,
    @ProtoNumber(5) val traceId: String,
    @ProtoNumber(10) val extInfo: Map<String, String>,
)

@Serializable
internal class QWebRsp(
    @ProtoNumber(1) val seq: Long = 0,
    @ProtoNumber(2) val retCode: Long = 0,
    @ProtoNumber(3) val errMsg: ByteArray = byteArrayOf(),
    @ProtoNumber(4) val busiBuff: ByteArray = byteArrayOf(),
)
