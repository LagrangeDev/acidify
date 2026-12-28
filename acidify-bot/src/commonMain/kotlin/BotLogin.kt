package org.ntqqrev.acidify.bot

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import org.ntqqrev.acidify.api.PasswordLoginStep
import org.ntqqrev.acidify.api.QrCodePollResult
import org.ntqqrev.acidify.api.QrCodeSession
import org.ntqqrev.acidify.api.QrCodeStatus
import org.ntqqrev.acidify.api.TicketRenewalResult
import org.ntqqrev.acidify.exception.UnexpectedUinException
import org.ntqqrev.acidify.exception.WtLoginException
import org.ntqqrev.acidify.model.AndroidSessionStore
import org.ntqqrev.acidify.model.PcSessionStore
import kotlin.time.Duration.Companion.milliseconds

/**
 * Opinionated PC login flow: existing tickets -> EasyLogin renewal -> QR code fallback.
 */
public suspend fun PcBot.login(
    queryIntervalMillis: Long = 3_000L,
    expectedUin: Long? = null,
    onQrCode: suspend (QrCodeSession) -> Unit = {},
    onQrCodeState: suspend (status: QrCodeStatus, scannedUin: Long?) -> Unit = { _, _ -> },
) {
    require(queryIntervalMillis >= 1_000L) { "queryIntervalMillis must be >= 1000" }
    val session = client.session as PcSessionStore
    client.connect()

    if (expectedUin != null && session.uin != expectedUin && (session.uin != 0L || session.a2.isNotEmpty() || session.encryptedA1.isNotEmpty())) {
        session.clearCredentials()
        session.uin = 0L
        session.uid = ""
        qrCodeLogin(queryIntervalMillis, expectedUin, null, onQrCode, onQrCodeState)
        return
    }

    if (session.a2.isNotEmpty()) {
        try {
            client.auth.online()
            onOnlineCompleted()
            return
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Fall through to EasyLogin renewal.
            logger.w(e) { "EasyLogin 续期失败，尝试使用二维码登录" }
        }
    }

    if (session.encryptedA1.isNotEmpty()) {
        when (val renewal = client.auth.renewTickets()) {
            is TicketRenewalResult.Success -> {
                client.auth.online()
                onOnlineCompleted()
                return
            }

            is TicketRenewalResult.UnusualDevice -> {
                qrCodeLogin(queryIntervalMillis, expectedUin, renewal.unusualSig, onQrCode, onQrCodeState)
                return
            }

            is TicketRenewalResult.Rejected -> {
                // Fall through to QR code login.
                logger.w { "EasyLogin 续期失败，尝试使用二维码登录" }
            }
        }
    }

    session.clearCredentials()
    qrCodeLogin(queryIntervalMillis, expectedUin, null, onQrCode, onQrCodeState)
}

public suspend fun PcBot.qrCodeLogin(
    queryIntervalMillis: Long = 3_000L,
    expectedUin: Long? = null,
    unusualSig: ByteArray? = null,
    onQrCode: suspend (QrCodeSession) -> Unit = {},
    onQrCodeState: suspend (status: QrCodeStatus, scannedUin: Long?) -> Unit = { _, _ -> },
) {
    require(queryIntervalMillis >= 1_000L) { "queryIntervalMillis must be >= 1000" }
    client.connect()
    val qr = client.auth.fetchQrCode(unusualSig)
    onQrCode(qr)

    val confirmed = whilePollingQrCode(qr, queryIntervalMillis, expectedUin, onQrCodeState)
    val _ = client.auth.completeQrLogin(confirmed, unusualSig)
    client.auth.online()
    onOnlineCompleted()
}

private suspend fun PcBot.whilePollingQrCode(
    qr: QrCodeSession,
    queryIntervalMillis: Long,
    expectedUin: Long?,
    onQrCodeState: suspend (status: QrCodeStatus, scannedUin: Long?) -> Unit,
): QrCodePollResult.Confirmed {
    while (true) {
        when (val poll = client.auth.queryQrCodeState(qr)) {
            is QrCodePollResult.Confirmed -> {
                onQrCodeState(QrCodeStatus.CONFIRMED, poll.uin)
                if (expectedUin != null && poll.uin != expectedUin) {
                    throw UnexpectedUinException(expectedUin, poll.uin)
                }
                return poll
            }

            is QrCodePollResult.Pending -> {
                onQrCodeState(poll.status, poll.scannedUin)
                when (poll.status) {
                    QrCodeStatus.EXPIRED -> error("QR code expired")
                    QrCodeStatus.CANCELLED -> error("QR login cancelled by user")
                    QrCodeStatus.UNKNOWN -> error("Unknown QR code state")
                    QrCodeStatus.WAITING_FOR_CONFIRMATION -> {
                        val scanned = poll.scannedUin
                        if (scanned != null && expectedUin != null && scanned != expectedUin) {
                            throw UnexpectedUinException(expectedUin, scanned)
                        }
                    }

                    else -> {}
                }
            }
        }
        delay(queryIntervalMillis.milliseconds)
    }
}

/**
 * Opinionated Android / Harmony login flow wrapping [org.ntqqrev.acidify.api.AndroidAuthApi]
 * step primitives into callback-driven verification for CLI / bot hosts.
 */
public suspend fun AndroidBot.login(
    onRequireCaptchaTicket: suspend (captchaUrl: String) -> String,
    onRequireSmsCode: suspend (countryCode: String, phone: String, smsUrl: String) -> String,
) {
    val session = client.session as AndroidSessionStore
    client.connect()

    if (session.wloginSigs.a2.isNotEmpty()) {
        try {
            client.auth.online()
            onOnlineCompleted()
            return
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.w(e) { "A2 登录失败，尝试使用 EasyLogin 续期" }
            session.clearCredentials()
        }
    }

    var step = client.auth.startPasswordLogin()
    while (true) {
        step = when (step) {
            is PasswordLoginStep.Success -> {
                client.auth.online()
                onOnlineCompleted()
                return
            }

            is PasswordLoginStep.NeedCaptcha -> {
                val ticket = onRequireCaptchaTicket(step.captchaUrl)
                client.auth.submitCaptcha(ticket)
            }

            is PasswordLoginStep.NeedDeviceLock -> {
                val fetched = client.auth.requestSmsCode()
                if (fetched is PasswordLoginStep.NeedSms) {
                    val code = onRequireSmsCode(step.countryCode, step.phone, step.smsUrl)
                    client.auth.submitSmsCode(code)
                } else {
                    fetched
                }
            }

            is PasswordLoginStep.NeedSms -> {
                val code = onRequireSmsCode(step.countryCode, step.phone, step.smsUrl)
                client.auth.submitSmsCode(code)
            }

            is PasswordLoginStep.Failed -> throw WtLoginException(step.state, step.tag, step.message)
        }
    }
}
