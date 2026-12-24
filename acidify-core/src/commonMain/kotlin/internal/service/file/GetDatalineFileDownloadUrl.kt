package org.ntqqrev.acidify.internal.service.file

import org.ntqqrev.acidify.exception.ServiceException
import org.ntqqrev.acidify.internal.proto.misc.Cmd0x346ApplyDownloadReq
import org.ntqqrev.acidify.internal.proto.misc.Cmd0x346ApplyDownloadResp
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.dataline.DatalineFileDownloadInfo

internal object GetDatalineFileDownloadUrl : Service<GetDatalineFileDownloadUrl.Req, DatalineFileDownloadInfo>(
    cmd = "OfflineFilleHandleSvr.pb_ftn_CMD_REQ_APPLY_DOWNLOAD-1200",
) {
    class Req(
        val fileUuid: String,
        val ownerType: Int = 2,
    )

    override fun build(ctx: ServiceContext, payload: Req): ByteArray =
        Cmd0x346ApplyDownloadReq(
            cmd = 1200,
            seq = 1,
            applyDownloadReq = Cmd0x346ApplyDownloadReq.ApplyDownloadReq(
                uin = ctx.uin,
                uuid = payload.fileUuid.encodeToByteArray(),
                ownerType = payload.ownerType,
            ),
            businessId = 3,
            clientType = 103,
            flagSupportMediaPlatform = 1,
        ).pbEncode()

    override fun parse(ctx: ServiceContext, payload: ByteArray): DatalineFileDownloadInfo {
        val body = payload.pbDecode<Cmd0x346ApplyDownloadResp>().applyDownloadResp
        if (body.retCode != 0) {
            throw ServiceException(cmd, body.retCode, body.retMsg)
        }
        val info = body.downloadInfo
        val path = info.downloadUrl
        val url = when {
            info.httpsDomain.isNotEmpty() && info.httpsPort > 0 && path.isNotEmpty() ->
                "https://${info.httpsDomain}:${info.httpsPort}$path"

            info.downloadDomain.isNotEmpty() && path.isNotEmpty() -> {
                val port = if (info.port > 0) ":${info.port}" else ""
                "http://${info.downloadDomain}$port$path"
            }

            info.downloadIp.isNotEmpty() && path.isNotEmpty() -> {
                val port = if (info.port > 0) ":${info.port}" else ""
                "http://${info.downloadIp}$port$path"
            }

            else -> ""
        }
        check(url.isNotEmpty()) {
            "Empty download url info in Cmd0x346ApplyDownloadResp"
        }
        return DatalineFileDownloadInfo(
            url = url,
            downloadIp = info.downloadIp,
            downloadDomain = info.downloadDomain,
            port = info.port,
            downloadUrlPath = path,
            httpsDomain = info.httpsDomain,
            httpsPort = info.httpsPort,
            downloadDns = info.downloadDns,
            cookie = info.cookie,
            downloadKeyHex = info.downloadKey.toHexString(),
            ipList = info.downloadIpList,
        )
    }
}
