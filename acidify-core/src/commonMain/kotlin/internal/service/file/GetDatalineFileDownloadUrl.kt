package org.ntqqrev.acidify.internal.service.file

import kotlinx.atomicfu.atomic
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
    private const val DATALINE_BUSINESS_ID = 38
    private const val DATALINE_CLIENT_TYPE = 104

    private val seqCounter = atomic(0)

    class Req(
        val fileUuid: String,
        val ownerType: Int = 2,
    )

    override fun build(ctx: ServiceContext, payload: Req): ByteArray =
        Cmd0x346ApplyDownloadReq(
            cmd = 1200,
            seq = seqCounter.incrementAndGet(),
            applyDownloadReq = Cmd0x346ApplyDownloadReq.ApplyDownloadReq(
                uin = ctx.uin,
                uuid = payload.fileUuid.encodeToByteArray(),
                ownerType = payload.ownerType,
            ),
            businessId = DATALINE_BUSINESS_ID,
            clientType = DATALINE_CLIENT_TYPE,
        ).pbEncode()

    override fun parse(ctx: ServiceContext, payload: ByteArray): DatalineFileDownloadInfo {
        val body = payload.pbDecode<Cmd0x346ApplyDownloadResp>().applyDownloadResp
        if (body.retCode != 0) {
            throw ServiceException(cmd, body.retCode, body.retMsg)
        }
        val info = body.downloadInfo
        val downloadKeyHex = info.downloadKey.toHexString()
        val rawPath = info.downloadUrl.ifEmpty {
            if (downloadKeyHex.isNotEmpty()) "/?rkey=$downloadKeyHex" else ""
        }
        val path = when {
            rawPath.isEmpty() -> ""
            rawPath.startsWith("/") -> rawPath
            else -> "/$rawPath"
        }
        val url = when {
            path.isEmpty() -> ""

            info.httpsDomain.isNotEmpty() && info.httpsPort > 0 ->
                "https://${info.httpsDomain}:${info.httpsPort}$path"

            info.httpsDomain.isNotEmpty() ->
                "https://${info.httpsDomain}$path"

            info.downloadDomain.isNotEmpty() -> {
                val port = if (info.port > 0) ":${info.port}" else ""
                "http://${info.downloadDomain}$port$path"
            }

            info.downloadDns.isNotEmpty() -> {
                val port = if (info.port > 0) ":${info.port}" else ""
                "http://${info.downloadDns}$port$path"
            }

            info.downloadIp.isNotEmpty() -> {
                val port = if (info.port > 0) ":${info.port}" else ""
                "http://${info.downloadIp}$port$path"
            }

            info.downloadIpList.isNotEmpty() -> {
                val port = if (info.port > 0) ":${info.port}" else ""
                "http://${info.downloadIpList.first()}$port$path"
            }

            else -> ""
        }
        check(url.isNotEmpty()) {
            "Empty download url info in Cmd0x346ApplyDownloadResp " +
                "(httpsDomain=${info.httpsDomain}, downloadDomain=${info.downloadDomain}, " +
                "downloadDns=${info.downloadDns}, downloadIp=${info.downloadIp}, " +
                "hasDownloadUrl=${info.downloadUrl.isNotEmpty()}, hasDownloadKey=${downloadKeyHex.isNotEmpty()})"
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
            downloadKeyHex = downloadKeyHex,
            ipList = info.downloadIpList,
        )
    }
}
