package org.ntqqrev.acidify.js.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.PcClient
import org.ntqqrev.acidify.js.model.JsQrCodePollResult
import org.ntqqrev.acidify.js.model.JsQrCodeSession
import org.ntqqrev.acidify.js.model.JsTicketRenewalResult
import org.ntqqrev.acidify.js.model.toConfirmed
import org.ntqqrev.acidify.js.model.toJs
import org.ntqqrev.acidify.js.model.toKotlin
import kotlin.js.Promise

@JsExport
@JsName("PcAuthApi")
public class JsPcAuthApi internal constructor(
    private val pcClient: PcClient,
    scope: CoroutineScope,
) : JsAuthApi(pcClient, scope) {
    public fun fetchQrCode(unusualSig: ByteArray? = null): Promise<JsQrCodeSession> = scope.promise {
        pcClient.auth.fetchQrCode(unusualSig).toJs()
    }

    public fun queryQrCodeState(
        session: JsQrCodeSession,
        resolveScannedUin: Boolean = true,
    ): Promise<JsQrCodePollResult> = scope.promise {
        pcClient.auth.queryQrCodeState(session.toKotlin(), resolveScannedUin).toJs()
    }

    public fun completeQrLogin(
        confirmed: JsQrCodePollResult,
        unusualSig: ByteArray? = null,
    ): Promise<String> = scope.promise {
        pcClient.auth.completeQrLogin(confirmed.toConfirmed(), unusualSig).toJson()
    }

    public fun renewTickets(): Promise<String> = scope.promise {
        pcClient.auth.renewTickets().toString()
    }

    public fun renewTicketsResult(): Promise<JsTicketRenewalResult> = scope.promise {
        pcClient.auth.renewTickets().toJs()
    }
}
