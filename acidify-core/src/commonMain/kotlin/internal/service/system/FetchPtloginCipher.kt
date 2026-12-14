package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.proto.oidb.FetchPtloginCipherReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchPtloginCipherResp
import org.ntqqrev.acidify.internal.service.NoInputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.PcAppInfo
import org.ntqqrev.acidify.model.PcSessionStore
import org.ntqqrev.acidify.model.PtloginCipher

internal object FetchPtloginCipher : NoInputOidbService<PtloginCipher>(0x773, 0) {
    private const val PTLOGIN_RELAY_FLAG = 255

    override fun buildOidb(ctx: ServiceContext, payload: Unit): ByteArray {
        require(ctx.appInfo is PcAppInfo && ctx.session is PcSessionStore) {
            "FetchPtloginCipher is only supported for PC protocol"
        }
        return FetchPtloginCipherReq(flag = PTLOGIN_RELAY_FLAG).pbEncode()
    }

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): PtloginCipher {
        val resp = payload.pbDecode<FetchPtloginCipherResp>()
        check(resp.aesKey.size == 16) {
            "Unexpected Oidb 0x773_0 aes_key length: ${resp.aesKey.size}"
        }
        check(resp.cipherTicket.isNotEmpty()) {
            "Oidb 0x773_0 returned empty cipher_ticket"
        }
        return PtloginCipher(
            aesKey = resp.aesKey,
            cipherTicket = resp.cipherTicket,
        )
    }
}
