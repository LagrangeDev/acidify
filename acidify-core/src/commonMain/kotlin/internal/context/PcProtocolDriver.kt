package org.ntqqrev.acidify.internal.context

import org.ntqqrev.acidify.ProtocolCapabilities
import org.ntqqrev.acidify.ProtocolKind
import org.ntqqrev.acidify.model.PcAppInfo
import org.ntqqrev.acidify.model.PcSessionStore
import org.ntqqrev.acidify.spi.SignProvider
import org.ntqqrev.acidify.spi.SignRequest
import org.ntqqrev.acidify.spi.SignResult

internal class PcProtocolDriver(
    override val appInfo: PcAppInfo,
    override val session: PcSessionStore,
    private val signProvider: SignProvider,
) : ProtocolDriver {
    override val capabilities: ProtocolCapabilities = ProtocolCapabilities(
        kind = ProtocolKind.PC,
        supportsQrLogin = true,
        supportsPasswordLogin = false,
        supportsEasyLogin = true,
        supportsInfoSync = true,
    )

    override val ntCoreVersion: Int? = null
    override val defaultSsoReservedMsgType: Int = 0

    override suspend fun sign(cmd: String, seq: Int, payload: ByteArray): SignResult? =
        signProvider.sign(
            SignRequest(
                uin = session.uin,
                cmd = cmd,
                seq = seq,
                payload = payload,
                guid = session.guid,
                version = appInfo.ptVersion,
                qua = appInfo.qua,
            ),
        )

    override suspend fun sendOnline(): Unit = TODO("BotOnline")
    override suspend fun fetchClientKey(): String = TODO("FetchClientKey")
    override fun fallbackSKey(): String? = null
}
