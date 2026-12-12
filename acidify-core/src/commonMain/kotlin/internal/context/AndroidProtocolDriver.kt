package org.ntqqrev.acidify.internal.context

import org.ntqqrev.acidify.ProtocolCapabilities
import org.ntqqrev.acidify.model.AndroidAppInfo
import org.ntqqrev.acidify.model.AndroidSessionStore
import org.ntqqrev.acidify.spi.AndroidSignProvider
import org.ntqqrev.acidify.spi.SignRequest
import org.ntqqrev.acidify.spi.SignResult

internal class AndroidProtocolDriver(
    override val appInfo: AndroidAppInfo,
    override val session: AndroidSessionStore,
    val signProvider: AndroidSignProvider,
) : ProtocolDriver {
    override val capabilities: ProtocolCapabilities = ProtocolCapabilities(
        kind = appInfo.protocolKind,
        supportsQrLogin = false,
        supportsPasswordLogin = true,
        supportsEasyLogin = false,
        supportsInfoSync = true,
    )

    override val ntCoreVersion: Int = 100
    override val defaultSsoReservedMsgType: Int = 32

    override suspend fun sign(cmd: String, seq: Int, payload: ByteArray): SignResult? {
        // TODO: filter by Android signRequiredCommand set before invoking signProvider
        return signProvider.sign(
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
    }

    override suspend fun sendOnline(): Unit = TODO("AndroidInfoSync")
    override suspend fun fetchClientKey(): String = TODO("AndroidFetchClientKey")
    override fun fallbackSKey(): String? =
        session.wloginSigs.sKey.takeIf { it.isNotEmpty() }?.toHexString()
}
