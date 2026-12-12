package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.api.QrCodePollResult
import org.ntqqrev.acidify.api.QrCodeSession
import org.ntqqrev.acidify.api.TicketRenewalResult

@JsExport
@JsName("QrCodeSession")
public class JsQrCodeSession internal constructor(
    public val url: String,
    public val png: ByteArray,
    public val qrSig: ByteArray,
    public val qrCodeString: String,
)

@JsExport
@JsName("QrCodePollResult")
public class JsQrCodePollResult internal constructor(
    public val status: String,
    public val scannedUin: Long? = null,
    public val uin: Long? = null,
    public val tgtgt: ByteArray? = null,
    public val encryptedA1: ByteArray? = null,
    public val noPicSig: ByteArray? = null,
)

@JsExport
@JsName("TicketRenewalResult")
public class JsTicketRenewalResult internal constructor(
    public val status: String,
    public val sessionJson: String? = null,
    public val unusualSig: ByteArray? = null,
    public val code: Int? = null,
    public val title: String? = null,
    public val message: String? = null,
)

internal fun QrCodeSession.toJs(): JsQrCodeSession = JsQrCodeSession(
    url = url,
    png = png,
    qrSig = qrSig,
    qrCodeString = qrCodeString,
)

internal fun JsQrCodeSession.toKotlin(): QrCodeSession = QrCodeSession(
    url = url,
    png = png,
    qrSig = qrSig,
    qrCodeString = qrCodeString,
)

internal fun QrCodePollResult.toJs(): JsQrCodePollResult = when (this) {
    is QrCodePollResult.Pending -> JsQrCodePollResult(
        status = status.toJs(),
        scannedUin = scannedUin,
    )

    is QrCodePollResult.Confirmed -> JsQrCodePollResult(
        status = "confirmed",
        uin = uin,
        tgtgt = tgtgt,
        encryptedA1 = encryptedA1,
        noPicSig = noPicSig,
    )
}

internal fun JsQrCodePollResult.toConfirmed(): QrCodePollResult.Confirmed {
    require(status == "confirmed") { "QR code login is not confirmed (status=$status)" }
    return QrCodePollResult.Confirmed(
        uin = requireNotNull(uin) { "uin is required for confirmed QR result" },
        tgtgt = requireNotNull(tgtgt) { "tgtgt is required for confirmed QR result" },
        encryptedA1 = requireNotNull(encryptedA1) { "encryptedA1 is required for confirmed QR result" },
        noPicSig = requireNotNull(noPicSig) { "noPicSig is required for confirmed QR result" },
    )
}

internal fun TicketRenewalResult.toJs(): JsTicketRenewalResult = when (this) {
    is TicketRenewalResult.Success -> JsTicketRenewalResult(
        status = "success",
        sessionJson = session.toJson(),
    )

    is TicketRenewalResult.UnusualDevice -> JsTicketRenewalResult(
        status = "unusual_device",
        unusualSig = unusualSig,
    )

    is TicketRenewalResult.Rejected -> JsTicketRenewalResult(
        status = "rejected",
        code = code,
        title = title,
        message = message,
    )
}
