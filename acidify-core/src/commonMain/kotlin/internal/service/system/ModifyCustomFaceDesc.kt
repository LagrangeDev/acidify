package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.exception.ServiceInternalException
import org.ntqqrev.acidify.internal.proto.oidb.FavEmojiDescReq
import org.ntqqrev.acidify.internal.proto.oidb.FavEmojiDescResp
import org.ntqqrev.acidify.internal.proto.oidb.FavEmojiPicInfo
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.face.CustomFaceDescUpdate

internal object ModifyCustomFaceDesc : OidbService<List<CustomFaceDescUpdate>, Unit>(0x902e, 1) {
    override fun buildOidb(ctx: ServiceContext, payload: List<CustomFaceDescUpdate>): ByteArray = FavEmojiDescReq(
        srcTerm = 1,
        clientVersion = "",
        opType = 3,
        modifyList = payload.map { item ->
            FavEmojiDescReq.ModifyReq(
                key = FavEmojiPicInfo(
                    resId = item.resId,
                    md5 = item.md5.ifEmpty { extractCustomFaceMd5(item.resId) },
                ),
                desc = item.desc,
            )
        },
    ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray) {
        val resp = payload.pbDecode<FavEmojiDescResp>()
        if (resp.retCode != 0) {
            throw ServiceInternalException(this, resp.retCode, resp.errMsg)
        }
    }
}
