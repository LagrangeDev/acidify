package org.ntqqrev.acidify.internal.proto.message.media

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoIntegerType
import kotlinx.serialization.protobuf.ProtoNumber
import kotlinx.serialization.protobuf.ProtoPacked
import kotlinx.serialization.protobuf.ProtoType

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.highway.protocol.subcmd0x501$ReqBody
@Serializable
internal class FetchHighwayInfoReq(
    @ProtoNumber(0x501) val reqBody: SubCmd0x501ReqBody = SubCmd0x501ReqBody(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: com.tencent.mobileqq.highway.protocol.subcmd0x501$SubCmd0x501ReqBody
    @Serializable
    internal class SubCmd0x501ReqBody(
        @ProtoNumber(1) val uin: Long = 0L,
        @ProtoNumber(2) val idcId: Int = 0,
        @ProtoNumber(3) val appid: Int = 0,
        @ProtoNumber(4) val loginSigType: Int = 0,
        @ProtoNumber(5) val loginSigTicket: ByteArray = byteArrayOf(),
        @ProtoNumber(6) val requestFlag: Int = 0,
        @ProtoNumber(7) @ProtoPacked val serviceTypes: List<Int> = emptyList(),
        @ProtoNumber(8) val bid: Int = 0,
        @ProtoNumber(9) val term: Int = 0,
        @ProtoNumber(10) val plat: Int = 0,
        @ProtoNumber(11) val net: Int = 0,
        @ProtoNumber(12) val caller: Int? = null,
        @ProtoNumber(15) val version: String = "",
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: com.tencent.mobileqq.highway.protocol.subcmd0x501$RspBody
@Serializable
internal class FetchHighwayInfoResp(
    @ProtoNumber(0x501) val respBody: SubCmd0x501RspBody = SubCmd0x501RspBody(),
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: com.tencent.mobileqq.highway.protocol.subcmd0x501$SubCmd0x501Rspbody
    @Serializable
    internal class SubCmd0x501RspBody(
        @ProtoNumber(1) val sigSession: ByteArray = byteArrayOf(),
        @ProtoNumber(2) val sessionKey: ByteArray = byteArrayOf(),
        @ProtoNumber(3) val addrs: List<SrvAddrs> = emptyList(),
        @ProtoNumber(4) val preConnection: Int = 0,
        @ProtoNumber(5) val csConn: Int = 0,
        @ProtoNumber(15) val bigdataPolicy: Int = 0,
        @ProtoNumber(16) val connAttemptDelay: Int = 0,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: com.tencent.mobileqq.highway.protocol.subcmd0x501$SubCmd0x501Rspbody$SrvAddrs
    @Serializable
    internal class SrvAddrs(
        @ProtoNumber(1) val serviceType: Int = 0,
        @ProtoNumber(2) val addrs: List<IpAddr> = emptyList(),
        @ProtoNumber(3) val fragmentSize: Int = 0,
        @ProtoNumber(5) val addrsV6: List<Ip6Addr> = emptyList(),
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: com.tencent.mobileqq.highway.protocol.subcmd0x501$SubCmd0x501Rspbody$IpAddr
    @Serializable
    internal class IpAddr(
        @ProtoNumber(1) val type: Int = 0,
        @ProtoNumber(2) @ProtoType(ProtoIntegerType.FIXED) val ip: Int = 0,
        @ProtoNumber(3) val port: Int = 0,
        @ProtoNumber(4) val area: Int = 0,
        @ProtoNumber(5) val sameIsp: Int = 0,
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: com.tencent.mobileqq.highway.protocol.subcmd0x501$SubCmd0x501Rspbody$Ip6Addr
    @Serializable
    internal class Ip6Addr(
        @ProtoNumber(1) val type: Int = 0,
        @ProtoNumber(2) val ip6: ByteArray = byteArrayOf(),
        @ProtoNumber(3) val port: Int = 0,
        @ProtoNumber(4) val area: Int = 0,
        @ProtoNumber(5) val sameIsp: Int = 0,
    )
}
