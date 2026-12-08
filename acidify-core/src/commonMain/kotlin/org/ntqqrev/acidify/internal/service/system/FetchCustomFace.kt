package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.AbstractClient
import org.ntqqrev.acidify.internal.proto.misc.FaceRoamRequest
import org.ntqqrev.acidify.internal.proto.misc.FaceRoamResponse
import org.ntqqrev.acidify.internal.service.NoInputService
import org.ntqqrev.acidify.internal.util.checkRetCode
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.struct.BotCustomFace

internal object FetchCustomFace : NoInputService<List<BotCustomFace>>("Faceroam.OpReq") {
    override fun build(client: AbstractClient, payload: Unit): ByteArray = FaceRoamRequest(
        comm = FaceRoamRequest.PlatInfo(
            imPlat = when (client.os.lowercase()) {
                "android" -> 109
                "ios" -> 110
                else -> 1
            },
            osVersion = "",
            qVersion = client.currentVersion,
        ),
        selfUin = client.uin,
        subCmd = 1,
        field6 = 1,
    ).pbEncode()

    override fun parse(client: AbstractClient, payload: ByteArray): List<BotCustomFace> {
        val resp = payload.pbDecode<FaceRoamResponse>()
        checkRetCode(resp.retCode, resp.errMsg)

        val userInfo = resp.userInfo
        val bid = userInfo.bid
        val uin = client.uin
        return userInfo.fileName.map { fileName ->
            parseSvrResId(resId = fileName, bid = bid, fallbackUin = uin)
        }
    }

    private fun parseSvrResId(resId: String, bid: String, fallbackUin: Long): BotCustomFace {
        val parts = resId.split('_')
        if (parts.size == 7) {
            val uinPart = parts[0]
            val isMarketFace = parts[3].toIntOrNull() == 1
            val md5 = parts[4]
            val emojiPackageId = if (isMarketFace) parts[5].toIntOrNull() else null
            val emojiId = if (isMarketFace) parts[6].ifEmpty { null } else null
            return BotCustomFace(
                url = "https://p.qpic.cn/$bid/$uinPart/$resId/0",
                resId = resId,
                md5 = md5,
                isMarketFace = isMarketFace,
                emojiPackageId = emojiPackageId,
                emojiId = emojiId,
            )
        }
        return BotCustomFace(
            url = "https://p.qpic.cn/$bid/$fallbackUin/$resId/0",
            resId = resId,
            md5 = "",
            isMarketFace = false,
            emojiPackageId = null,
            emojiId = null,
        )
    }
}
