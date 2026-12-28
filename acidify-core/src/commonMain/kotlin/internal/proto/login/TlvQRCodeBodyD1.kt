package org.ntqqrev.acidify.internal.proto.login

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qqlogin.qrlogin.extinfo.QrLoginExtInfo$QrExtInfo
@Serializable
internal class TlvQRCodeBodyD1Req(
    @ProtoNumber(1) val system: DevInfo = DevInfo(),
    @ProtoNumber(4) val genInfo: GenInfo? = null,
) {
    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: qqlogin.qrlogin.extinfo.QrLoginExtInfo$DevInfo
    @Serializable
    internal class DevInfo(
        @ProtoNumber(1) val os: String = "",
        @ProtoNumber(2) val deviceName: String = "",
    )

    // Verified against Android QQ version 9.5.0.44475, 2026-12-28
    // Upstream PB: qqlogin.qrlogin.extinfo.QrLoginExtInfo$GenInfo
    @Serializable
    internal class GenInfo(
        @ProtoNumber(1) val clientType: Int? = null,
        @ProtoNumber(2) val clientVer: Int? = null,
        @ProtoNumber(3) val clientAppid: Int? = null,
        @ProtoNumber(6) val type: Int? = null,
    )
}

// Verified against Android QQ version 9.5.0.44475, 2026-12-28
// Upstream PB: qqlogin.qrlogin.extinfo.QrLoginExtInfo$QrExtInfo
@Serializable
internal class TlvQRCodeBodyD1Resp(
    @ProtoNumber(1) val devInfo: TlvQRCodeBodyD1Req.DevInfo? = null,
    @ProtoNumber(2) val qrCodeUrl: String = "",
    @ProtoNumber(3) val qrCodeString: String = "",
)