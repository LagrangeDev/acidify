package org.ntqqrev.acidify.internal.service.file

import kotlinx.atomicfu.atomic
import org.ntqqrev.acidify.exception.ServiceException
import org.ntqqrev.acidify.internal.proto.misc.Cmd0x346Req
import org.ntqqrev.acidify.internal.proto.misc.Cmd0x346Resp
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

/**
 * `cmd_0x346` FTN file upload authorization services for QQ Dataline
 * (matching NTQQ `FTNUploadTask::SendRequestFTN`):
 * - [V3] (`1700`, `OfflineFilleHandleSvr.pb_ftn_CMD_REQ_APPLY_UPLOAD_V3-1700`) for files `<= 100 MB` (full SHA-1).
 * - [V2] (`1600`, `OfflineFilleHandleSvr.pb_ftn_CMD_REQ_APPLY_UPLOAD_V2-1600`) for files `> 100 MB` (TriSHA-1).
 */
internal object ApplyDatalineFileUpload {
    internal const val LARGE_FILE_THRESHOLD: Long = 100L * 1024L * 1024L // 0x6400000 (100 MB)
    internal const val DATALINE_BUSINESS_ID: Int = 38
    internal const val DATALINE_CLIENT_TYPE: Int = 104

    private val seqCounter = atomic(0)

    class Req(
        val fileName: String,
        val fileSize: Long,
        val md510M: ByteArray,
        val sha: ByteArray,
    )

    class Resp(
        val fileUuid: String,
        val uploadKey: ByteArray,
        val fileExist: Boolean,
        val uploadedSize: Long,
        val packSize: Int,
        val uploadMethod: Int,
        val sha: ByteArray,
        val uploadIp: String,
        val uploadDomain: String,
        val uploadPort: Int,
        val uploadIpList: List<String>,
        val httpsPort: Int,
        val httpsDomain: String,
        val uploadDns: String,
    )

    internal object V2 : Service<Req, Resp>(
        cmd = "OfflineFilleHandleSvr.pb_ftn_CMD_REQ_APPLY_UPLOAD_V2-1600",
    ) {
        override fun build(ctx: ServiceContext, payload: Req): ByteArray =
            Cmd0x346Req(
                cmd = 1600,
                seq = seqCounter.incrementAndGet(),
                applyUploadV2Req = buildInnerReq(ctx, payload),
                businessId = DATALINE_BUSINESS_ID,
                clientType = DATALINE_CLIENT_TYPE,
            ).pbEncode()

        override fun parse(ctx: ServiceContext, payload: ByteArray): Resp {
            val body = payload.pbDecode<Cmd0x346Resp>().applyUploadV2Resp
            if (body.retCode != 0) {
                throw ServiceException(cmd, body.retCode, body.retMsg)
            }
            val fileUuid = body.uuid.decodeToString()
            check(fileUuid.isNotEmpty()) {
                "Empty file uuid in $cmd response"
            }
            return Resp(
                fileUuid = fileUuid,
                uploadKey = body.uploadKey,
                fileExist = body.boolFileExist != 0L,
                uploadedSize = body.uploadedSize,
                packSize = body.packSize,
                uploadMethod = body.uploadMethod,
                sha = body.sha,
                uploadIp = body.uploadIp,
                uploadDomain = body.uploadDomain,
                uploadPort = body.uploadPort,
                uploadIpList = body.uploadIpList,
                httpsPort = body.httpsPort,
                httpsDomain = body.httpsDomain,
                uploadDns = body.uploadDns,
            )
        }
    }

    internal object V3 : Service<Req, Resp>(
        cmd = "OfflineFilleHandleSvr.pb_ftn_CMD_REQ_APPLY_UPLOAD_V3-1700",
    ) {
        override fun build(ctx: ServiceContext, payload: Req): ByteArray =
            Cmd0x346Req(
                cmd = 1700,
                seq = seqCounter.incrementAndGet(),
                applyUploadV3Req = buildInnerReq(ctx, payload),
                businessId = DATALINE_BUSINESS_ID,
                clientType = DATALINE_CLIENT_TYPE,
            ).pbEncode()

        override fun parse(ctx: ServiceContext, payload: ByteArray): Resp {
            val body = payload.pbDecode<Cmd0x346Resp>().applyUploadV3Resp
            if (body.retCode != 0) {
                throw ServiceException(cmd, body.retCode, body.retMsg)
            }
            val fileUuid = body.uuid.decodeToString()
            check(fileUuid.isNotEmpty()) {
                "Empty file uuid in $cmd response"
            }
            return Resp(
                fileUuid = fileUuid,
                uploadKey = body.uploadKey,
                fileExist = body.boolFileExist != 0L,
                uploadedSize = body.uploadedSize,
                packSize = body.packSize,
                uploadMethod = 0,
                sha = byteArrayOf(),
                uploadIp = body.uploadIp,
                uploadDomain = body.uploadDomain,
                uploadPort = body.uploadPort,
                uploadIpList = body.uploadIpList,
                httpsPort = body.httpsPort,
                httpsDomain = body.httpsDomain,
                uploadDns = body.uploadDns,
            )
        }
    }

    private fun buildInnerReq(ctx: ServiceContext, payload: Req): Cmd0x346Req.ApplyUploadReq =
        Cmd0x346Req.ApplyUploadReq(
            senderUin = ctx.uin,
            recverUin = ctx.uin,
            fileSize = payload.fileSize,
            fileName = payload.fileName,
            md510MCheckSum = payload.md510M,
            sha = payload.sha,
            localPath = payload.fileName,
            dangerLevel = 0,
            totalSpace = 0L,
        )
}
