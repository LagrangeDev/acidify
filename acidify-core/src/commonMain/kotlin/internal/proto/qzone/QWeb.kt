package org.ntqqrev.acidify.internal.proto.qzone

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: NS_QWEB_PROTOCAL.PROTOCAL$StQWebReq
@Serializable
internal class QWebReq(
    @ProtoNumber(1) val seq: Long,
    @ProtoNumber(2) val qua: String,
    @ProtoNumber(3) val deviceInfo: String? = null,
    @ProtoNumber(4) val busiBuff: ByteArray,
    @ProtoNumber(5) val traceId: String,
    @ProtoNumber(6) val module: String? = null,
    @ProtoNumber(7) val cmdName: String? = null,
    @ProtoNumber(10) val extInfo: Map<String, String>,
    @ProtoNumber(11) val contentType: Int? = null,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: NS_QWEB_PROTOCAL.PROTOCAL$StQWebRsp
@Serializable
internal class QWebRsp(
    @ProtoNumber(1) val seq: Long = 0,
    @ProtoNumber(2) val retCode: Long = 0,
    @ProtoNumber(3) val errMsg: ByteArray = byteArrayOf(),
    @ProtoNumber(4) val busiBuff: ByteArray = byteArrayOf(),
    @ProtoNumber(5) val extInfo: Map<String, String> = emptyMap(),
)
