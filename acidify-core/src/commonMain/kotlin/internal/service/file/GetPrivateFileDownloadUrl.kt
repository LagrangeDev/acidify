package org.ntqqrev.acidify.internal.service.file

import org.ntqqrev.acidify.internal.proto.oidb.Oidb0xE37Req
import org.ntqqrev.acidify.internal.proto.oidb.Oidb0xE37Resp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object GetPrivateFileDownloadUrl : OidbService<GetPrivateFileDownloadUrl.Req, String>(0xe37, 1200) {
    class Req(
        val fileUuid: String,
        val fileHash: String,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray =
        Oidb0xE37Req(
            subCommand = 1200,
            seq = 1,
            downloadBody = Oidb0xE37Req.ApplyDownloadReq(
                selfUid = ctx.uid,
                fileUuid = payload.fileUuid,
                type = 2,
                fileHash = payload.fileHash,
                t2 = 0,
            ),
            businessId = 3,
            clientType = 103,
            flagSupportMediaPlatform = 1,
            extensionReq = Oidb0xE37Req.ExtensionReq(downloadUrlType = 1),
        ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): String {
        val body = payload.pbDecode<Oidb0xE37Resp>().downloadBody
        checkRetCode(body.retCode, body.retMsg)
        val resp = body.result
        val server = resp.downloadIp
        val port = resp.port
        val urlPath = resp.downloadUrl
        check(server.isNotEmpty() && urlPath.isNotEmpty()) {
            "Empty download url info in Oidb0xE37Resp"
        }
        return "http://$server:$port$urlPath&isthumb=0"
    }
}
