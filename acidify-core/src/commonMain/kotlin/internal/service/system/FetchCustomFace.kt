package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.exception.ServiceInternalException
import org.ntqqrev.acidify.internal.proto.misc.FaceRoamRequest
import org.ntqqrev.acidify.internal.proto.misc.FaceRoamResponse
import org.ntqqrev.acidify.internal.service.NoInputService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.face.CustomFace

internal object FetchCustomFace : NoInputService<List<CustomFace>>("Faceroam.OpReq") {
    override fun build(ctx: ServiceContext, payload: Unit): ByteArray = FaceRoamRequest(
        comm = FaceRoamRequest.PlatInfo(
            imPlat = ctx.faceRoamImPlat(),
            osVersion = "",
            qVersion = ctx.appInfo.currentVersion,
        ),
        selfUin = ctx.uin,
        subCmd = 1,
        capacityIncr = 1,
    ).pbEncode()

    override fun parse(ctx: ServiceContext, payload: ByteArray): List<CustomFace> {
        val resp = payload.pbDecode<FaceRoamResponse>()
        if (resp.retCode != 0L) {
            throw ServiceInternalException(this, resp.retCode.toInt(), resp.errMsg)
        }

        val userInfo = resp.userInfo
        val bid = userInfo.bid
        val uin = ctx.uin
        return userInfo.fileName.map { fileName ->
            parseSvrResId(resId = fileName, bid = bid, fallbackUin = uin)
        }
    }

    private fun parseSvrResId(resId: String, bid: String, fallbackUin: Long): CustomFace {
        val parts = resId.split('_')
        if (parts.size == 7) {
            val uinPart = parts[0]
            val isMarketFace = parts[3].toIntOrNull() == 1
            val md5 = parts[4]
            val emojiPackageId = if (isMarketFace) parts[5].toIntOrNull() else null
            val emojiId = if (isMarketFace) parts[6].ifEmpty { null } else null
            return CustomFace(
                url = "https://p.qpic.cn/$bid/$uinPart/$resId/0",
                resId = resId,
                md5 = md5,
                isMarketFace = isMarketFace,
                emojiPackageId = emojiPackageId,
                emojiId = emojiId,
            )
        }
        return CustomFace(
            url = "https://p.qpic.cn/$bid/$fallbackUin/$resId/0",
            resId = resId,
            md5 = "",
            isMarketFace = false,
            emojiPackageId = null,
            emojiId = null,
        )
    }
}

internal fun ServiceContext.faceRoamImPlat(): Long = when (appInfo.os.lowercase()) {
    "android" -> 109L
    "ios" -> 110L
    else -> 1L
}

internal fun extractCustomFaceMd5(resId: String): String {
    val parts = resId.split('_')
    return if (parts.size == 7) parts[4] else ""
}
