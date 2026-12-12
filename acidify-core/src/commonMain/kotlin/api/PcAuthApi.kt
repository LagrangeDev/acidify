package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.model.PcSessionStore

/**
 * Primitive authentication steps for PC NTQQ accounts (QR code login and NTLogin ticket renewal).
 */
public class PcAuthApi internal constructor(
    private val client: AcidifyClient<*>,
) : AuthApi {
    public suspend fun fetchQrCode(unusualSig: ByteArray? = null): QrCodeSession =
        TODO("WtLogin.TransEmp.FetchQRCode")

    public suspend fun queryQrCodeState(session: QrCodeSession): QrCodePollResult =
        TODO("WtLogin.TransEmp.QueryQRCodeState")

    public suspend fun completeQrLogin(
        confirmed: QrCodePollResult.Confirmed,
        unusualSig: ByteArray? = null,
    ): PcSessionStore = TODO("WtLogin.PCLogin / NTLogin.UnusualEasyLogin")

    public suspend fun renewTickets(): TicketRenewalResult =
        TODO("KeyExchange + NTLogin.EasyLogin")

    override suspend fun online(): Unit =
        TODO("BotOnline")

    override suspend fun offline(): Unit =
        TODO("BotOffline")
}
