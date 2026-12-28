package org.ntqqrev.acidify.internal.service.message

import org.ntqqrev.acidify.exception.ServiceInternalException
import org.ntqqrev.acidify.internal.proto.message.media.*
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

private val LEGACY_PIC_BUILD_VER = "8.6.1 ".encodeToByteArray()

internal object OffPicDown : Service<OffPicDown.Req, String>("LongConn.OffPicDown") {
    internal const val RESOURCE_PREFIX = "offpic:"
    internal const val DEFAULT_DOMAIN = "c2cpicdw.qpic.cn"

    internal class Req(
        val peerUid: String,
        val fileResId: String,
        val picUpTimestamp: Long = 0L,
        val useHttps: Boolean = true,
    )

    internal fun encodeResourceId(peerUid: String, fileResId: String): String =
        "$RESOURCE_PREFIX$peerUid:$fileResId"

    internal fun decodeResourceId(resourceId: String): Req? {
        if (!resourceId.startsWith(RESOURCE_PREFIX)) return null
        val rest = resourceId.substring(RESOURCE_PREFIX.length)
        val sepIndex = rest.indexOf(':')
        if (sepIndex < 0) return null
        val peerUid = rest.substring(0, sepIndex)
        val fileResId = rest.substring(sepIndex + 1)
        if (fileResId.isEmpty()) return null
        return Req(peerUid = peerUid, fileResId = fileResId)
    }

    override fun build(ctx: ServiceContext, payload: Req): ByteArray = OffPicDownReqBody(
        subCmd = 2,
        getImgUrlReq = listOf(
            OffPicGetImgUrlReq(
                dstUin = ctx.uin,
                fileResId = payload.fileResId.encodeToByteArray(),
                urlFlag = 4,
                urlType = 32,
                reqTerm = 5,
                reqPlatformType = 9,
                srcFileType = 1,
                addressBook = false,
                buType = 8,
                buildVer = LEGACY_PIC_BUILD_VER,
                picUpTimestamp = payload.picUpTimestamp,
                reqTransferType = if (payload.useHttps) 2 else 1,
                srcUid = payload.peerUid,
            ),
        ),
        netType = 3,
    ).pbEncode()

    override fun parse(ctx: ServiceContext, payload: ByteArray): String {
        val rspBody = payload.pbDecode<OffPicDownRspBody>()
        val rsp = rspBody.getImgUrlRsp.firstOrNull()
            ?: throw ServiceInternalException(this, -1, "Empty LongConn.OffPicDown response")
        if (rsp.result != 0) {
            throw ServiceInternalException(
                this,
                rsp.result,
                rsp.failMsg.ifEmpty { "LongConn.OffPicDown failed" },
            )
        }
        val urlPara = rsp.originalDownPara
            .ifEmpty { rsp.bigDownPara }
            .ifEmpty { rsp.thumbDownPara }
        if (urlPara.isEmpty()) {
            throw ServiceInternalException(this, -1, "Empty download url in LongConn.OffPicDown response")
        }
        val scheme = if ((rsp.httpsUrlFlag and 1) != 0) "https" else "http"
        val domain = rsp.downDomain.ifEmpty { DEFAULT_DOMAIN }
        val path = if (urlPara.startsWith("/")) urlPara else "/$urlPara"
        return "$scheme://$domain$path"
    }
}

internal object GroupPicDown : Service<GroupPicDown.Req, String>("ImgStore.GroupPicDown") {
    internal const val RESOURCE_PREFIX = "grouppic:"
    internal const val DEFAULT_DOMAIN = "gchat.qpic.cn"

    internal class Req(
        val groupUin: Long,
        val fileId: Long,
        val md5: ByteArray,
        val picUpTimestamp: Long = 0L,
        val useHttps: Boolean = true,
    )

    internal fun encodeResourceId(groupUin: Long, fileId: Long, md5Hex: String): String =
        "$RESOURCE_PREFIX$groupUin:$fileId:${md5Hex.lowercase()}"

    internal fun decodeResourceId(resourceId: String): Req? {
        if (!resourceId.startsWith(RESOURCE_PREFIX)) return null
        val parts = resourceId.substring(RESOURCE_PREFIX.length).split(':', limit = 3)
        if (parts.size != 3) return null
        val groupUin = parts[0].toLongOrNull()?.takeIf { it > 0L } ?: return null
        val fileId = parts[1].toLongOrNull() ?: return null
        val md5Hex = parts[2]
        val md5 = if (md5Hex.isEmpty()) {
            byteArrayOf()
        } else {
            runCatching { md5Hex.hexToByteArray() }.getOrNull() ?: return null
        }
        if (fileId == 0L && md5.isEmpty()) return null
        return Req(groupUin = groupUin, fileId = fileId, md5 = md5)
    }

    override fun build(ctx: ServiceContext, payload: Req): ByteArray = GroupPicDownReqBody(
        netType = 3,
        subCmd = 2,
        getImgUrlReq = listOf(
            GroupPicGetImgUrlReq(
                groupCode = payload.groupUin,
                dstUin = ctx.uin,
                fileId = payload.fileId,
                fileMd5 = payload.md5,
                urlFlag = 4,
                urlType = 32,
                reqTerm = 5,
                reqPlatformType = 9,
                buType = 212,
                buildVer = LEGACY_PIC_BUILD_VER,
                fileId64 = 0L,
                picUpTimestamp = payload.picUpTimestamp,
                reqTransferType = if (payload.useHttps) 2 else 1,
            ),
        ),
    ).pbEncode()

    override fun parse(ctx: ServiceContext, payload: ByteArray): String {
        val rspBody = payload.pbDecode<GroupPicDownRspBody>()
        val rsp = rspBody.getImgUrlRsp.firstOrNull()
            ?: throw ServiceInternalException(this, -1, "Empty ImgStore.GroupPicDown response")
        if (rsp.result != 0) {
            throw ServiceInternalException(
                this,
                rsp.result,
                rsp.failMsg.ifEmpty { "ImgStore.GroupPicDown failed" },
            )
        }
        val urlPara = rsp.originalDownPara
            .ifEmpty { rsp.bigDownPara }
            .ifEmpty { rsp.thumbDownPara }
        if (urlPara.isEmpty()) {
            throw ServiceInternalException(this, -1, "Empty download url in ImgStore.GroupPicDown response")
        }
        val scheme = if ((rsp.httpsUrlFlag and 1) != 0) "https" else "http"
        val domain = rsp.downDomain.ifEmpty { DEFAULT_DOMAIN }
        val path = if (urlPara.startsWith("/")) urlPara else "/$urlPara"
        return "$scheme://$domain$path"
    }
}
