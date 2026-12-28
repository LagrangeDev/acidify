package org.ntqqrev.acidify.internal.proto.message.media

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.highway.protocol.CSDataHighwayHead$ReqDataHighwayHead
@Serializable
internal class ReqDataHighwayHead(
    @ProtoNumber(1) val msgBaseHead: DataHighwayHead = DataHighwayHead(),
    @ProtoNumber(2) val msgSegHead: SegHead = SegHead(),
    @ProtoNumber(3) val bytesReqExtendInfo: ByteArray = byteArrayOf(),
    @ProtoNumber(4) val timestamp: Long = 0L,
    @ProtoNumber(5) val msgLoginSigHead: LoginSigHead = LoginSigHead(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.highway.protocol.CSDataHighwayHead$RspDataHighwayHead
@Serializable
internal class RespDataHighwayHead(
    @ProtoNumber(1) val msgBaseHead: DataHighwayHead = DataHighwayHead(),
    @ProtoNumber(2) val msgSegHead: SegHead = SegHead(),
    @ProtoNumber(3) val errorCode: Int = 0,
    @ProtoNumber(4) val allowRetry: Int = 0,
    @ProtoNumber(5) val cacheCost: Int = 0,
    @ProtoNumber(6) val htCost: Int = 0,
    @ProtoNumber(7) val bytesRspExtendInfo: ByteArray = byteArrayOf(),
    @ProtoNumber(8) val timestamp: Long = 0L,
    @ProtoNumber(9) val range: Long = 0L,
    @ProtoNumber(10) val isReset: Int = 0,
    @ProtoNumber(11) val delayTime: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.highway.protocol.CSDataHighwayHead$DataHighwayHead
@Serializable
internal class DataHighwayHead(
    @ProtoNumber(1) val version: Int = 0,
    @ProtoNumber(2) val uin: String = "",
    @ProtoNumber(3) val command: String = "",
    @ProtoNumber(4) val seq: Int = 0,
    @ProtoNumber(5) val retryTimes: Int = 0,
    @ProtoNumber(6) val appId: Int = 0,
    @ProtoNumber(7) val dataFlag: Int = 0,
    @ProtoNumber(8) val commandId: Int = 0,
    @ProtoNumber(9) val buildVer: ByteArray = byteArrayOf(),
    @ProtoNumber(10) val localeId: Int = 0,
    @ProtoNumber(11) val envId: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.highway.protocol.CSDataHighwayHead$LoginSigHead
@Serializable
internal class LoginSigHead(
    @ProtoNumber(1) val uint32LoginSigType: Int = 0,
    @ProtoNumber(2) val bytesLoginSig: ByteArray = byteArrayOf(),
    @ProtoNumber(3) val appId: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.highway.protocol.CSDataHighwayHead$SegHead
@Serializable
internal class SegHead(
    @ProtoNumber(1) val serviceId: Int = 0,
    @ProtoNumber(2) val filesize: Long = 0L,
    @ProtoNumber(3) val dataOffset: Long = 0L,
    @ProtoNumber(4) val dataLength: Int = 0,
    @ProtoNumber(5) val retCode: Int = 0,
    @ProtoNumber(6) val serviceTicket: ByteArray = byteArrayOf(),
    @ProtoNumber(7) val flag: Int = 0,
    @ProtoNumber(8) val md5: ByteArray = byteArrayOf(),
    @ProtoNumber(9) val fileMd5: ByteArray = byteArrayOf(),
    @ProtoNumber(10) val cacheAddr: Int = 0,
    @ProtoNumber(11) val queryTimes: Int = 0,
    @ProtoNumber(12) val updateCacheIp: Int = 0,
    @ProtoNumber(13) val cachePort: Int = 0,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.highway.protocol.CSDataHighwayHead$RspBody
@Serializable
internal class QueryHoleRspBody(
    @ProtoNumber(1) val queryHoleRsp: QueryHoleRsp = QueryHoleRsp(),
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.highway.protocol.CSDataHighwayHead$QueryHoleRsp
@Serializable
internal class QueryHoleRsp(
    @ProtoNumber(1) val result: Int = 0,
    @ProtoNumber(2) val dataHole: List<DataHole> = emptyList(),
    @ProtoNumber(3) val compFlag: Boolean = false,
)

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.highway.protocol.CSDataHighwayHead$DataHole
@Serializable
internal class DataHole(
    @ProtoNumber(1) val begin: Long = 0L,
    @ProtoNumber(2) val end: Long = 0L,
)
