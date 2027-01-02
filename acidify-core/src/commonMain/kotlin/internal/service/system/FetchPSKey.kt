package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.proto.oidb.FetchPsKeyReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchPsKeyResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal sealed class FetchPSKey(isReserved: Boolean) : OidbService<List<String>, Map<String, String>>(0x102a, 0, isReserved) {
    override fun buildOidb(ctx: ServiceContext, payload: List<String>): ByteArray =
        FetchPsKeyReq(domains = payload).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): Map<String, String> =
        payload.pbDecode<FetchPsKeyResp>().psKeyEntries

    object Normal : FetchPSKey(isReserved = false)
    object Reserved : FetchPSKey(isReserved = true)
}
