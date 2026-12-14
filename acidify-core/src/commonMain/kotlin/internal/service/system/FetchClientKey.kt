package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.proto.oidb.FetchClientKeyResp
import org.ntqqrev.acidify.internal.service.NoInputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.model.ClientKeyInfo
import org.ntqqrev.acidify.model.PcAppInfo
import org.ntqqrev.acidify.model.PcSessionStore

internal object FetchClientKey : NoInputOidbService<ClientKeyInfo>(0x102a, 1) {
    private const val DEFAULT_KEY_INDEX = 19
    private const val DEFAULT_EXPIRE_TIME_SECONDS = 1800L

    // It's actually empty!
    override fun buildOidb(ctx: ServiceContext, payload: Unit): ByteArray {
        require(ctx.appInfo is PcAppInfo && ctx.session is PcSessionStore) {
            "FetchClientKey is only supported for PC protocol"
        }
        return ByteArray(0)
    }

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): ClientKeyInfo {
        val resp = payload.pbDecode<FetchClientKeyResp>()
        check(resp.clientKey.isNotEmpty()) {
            "Oidb 0x102a_1 returned empty client_key"
        }
        return ClientKeyInfo(
            clientKey = resp.clientKey,
            keyIndex = if (resp.keyIndex > 0) resp.keyIndex else DEFAULT_KEY_INDEX,
            expireTime = if (resp.expireTime > 0L) resp.expireTime else DEFAULT_EXPIRE_TIME_SECONDS,
        )
    }
}
