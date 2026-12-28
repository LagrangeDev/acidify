package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.exception.ServiceInternalException
import org.ntqqrev.acidify.internal.proto.oidb.FavEmojiDescReq
import org.ntqqrev.acidify.internal.proto.oidb.FavEmojiDescResp
import org.ntqqrev.acidify.internal.proto.oidb.FavEmojiPicInfo
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object FetchCustomFaceDescs : OidbService<List<String>, Map<String, String>>(0x902e, 1) {
    override fun buildOidb(ctx: ServiceContext, payload: List<String>): ByteArray = FavEmojiDescReq(
        srcTerm = 1,
        clientVersion = "",
        opType = 2,
        queryList = payload.map { resId ->
            FavEmojiPicInfo(
                resId = resId,
                md5 = extractCustomFaceMd5(resId),
            )
        },
    ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): Map<String, String> {
        val resp = payload.pbDecode<FavEmojiDescResp>()
        if (resp.retCode != 0) {
            throw ServiceInternalException(this, resp.retCode, resp.errMsg)
        }
        return buildMap(resp.items.size) {
            for (item in resp.items) {
                val resId = item.key.resId
                if (resId.isNotEmpty()) {
                    put(resId, item.customDesc.ifEmpty { item.defaultDesc })
                }
            }
        }
    }
}
