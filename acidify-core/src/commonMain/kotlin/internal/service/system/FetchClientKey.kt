package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.proto.oidb.FetchClientKeyResp
import org.ntqqrev.acidify.internal.service.NoInputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.model.PcAppInfo
import org.ntqqrev.acidify.model.PcSessionStore

internal object FetchClientKey : NoInputOidbService<String>(0x102a, 1) {
    // It's actually empty!
    override fun buildOidb(ctx: ServiceContext, payload: Unit): ByteArray {
        require(ctx.appInfo is PcAppInfo && ctx.session is PcSessionStore) {
            "FetchClientKey is only supported for PC protocol"
        }
        return ByteArray(0)
    }

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): String =
        payload.pbDecode<FetchClientKeyResp>().clientKey
}
