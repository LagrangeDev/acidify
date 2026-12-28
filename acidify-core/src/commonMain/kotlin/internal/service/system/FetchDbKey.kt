package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.proto.oidb.Oidb0xcdeReq
import org.ntqqrev.acidify.internal.proto.oidb.Oidb0xcdeResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.DbEncryptKey

internal object FetchDbEncryptKey : OidbService<Int, DbEncryptKey>(0xcde, 1) {
    override fun buildOidb(ctx: ServiceContext, payload: Int): ByteArray = Oidb0xcdeReq(
        encryptReq = Oidb0xcdeReq.GetEncryptKeyReq(keyType = payload),
    ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): DbEncryptKey {
        val resp = payload.pbDecode<Oidb0xcdeResp>().encryptResp
            ?: error("Missing encryptResp in OidbSvcTrpcTcp.0xcde_1 response")
        return DbEncryptKey(
            key = resp.key,
            meta = resp.meta,
        )
    }
}

internal object FetchDbDecryptKey : OidbService<ByteArray, ByteArray>(0xcde, 2) {
    override fun buildOidb(ctx: ServiceContext, payload: ByteArray): ByteArray = Oidb0xcdeReq(
        decryptReq = Oidb0xcdeReq.GetDecryptKeyReq(meta = payload),
    ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): ByteArray {
        val resp = payload.pbDecode<Oidb0xcdeResp>().decryptResp
            ?: error("Missing decryptResp in OidbSvcTrpcTcp.0xcde_2 response")
        return resp.key
    }
}
