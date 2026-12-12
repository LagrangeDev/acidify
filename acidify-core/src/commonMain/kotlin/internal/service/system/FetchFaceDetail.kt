package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.proto.oidb.FetchFaceDetailReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchFaceDetailResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.service.system.FetchFaceDetails.toFaceDetail
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.face.FaceDetail

internal object FetchFaceDetail : OidbService<String, FaceDetail?>(0x9155, 1) {
    override fun buildOidb(ctx: ServiceContext, payload: String): ByteArray = FetchFaceDetailReq(
        emojiId = payload,
        emojiInfo = FetchFaceDetailReq.EmojiInfo(
            idType = 0, // EMOJI_ID_TYPE
            emojiId = payload,
            qzoneCode = "",
        ),
    ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): FaceDetail? {
        val resp = payload.pbDecode<FetchFaceDetailResp>()
        return resp.emoji?.takeIf { it.qSid.isNotEmpty() }?.toFaceDetail()
    }
}
