package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.proto.oidb.FetchFaceDetailReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchFaceDetailResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.service.system.FetchFaceDetails.toFaceDetail
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.face.SystemFaceDetailResult

internal object FetchFaceDetail : OidbService<FetchFaceDetail.Req, SystemFaceDetailResult>(0x9155, 1) {
    internal class Req private constructor(
        val idType: Int,
        val emojiId: String? = null,
        val qzoneCode: String? = null,
        val interactStickerPackId: Int? = null,
        val interactStickerId: Int? = null,
    ) {
        companion object {
            fun byEmojiId(emojiId: String): Req = Req(
                idType = 0, // EMOJI_ID_TYPE
                emojiId = emojiId,
            )

            fun byQzoneCode(qzoneCode: String): Req = Req(
                idType = 1, // QZONE_CODE_ID_TYPE
                qzoneCode = qzoneCode,
            )

            fun byInteractId(packId: Int, stickerId: Int): Req = Req(
                idType = 2, // INTERACT_ID_TYPE
                interactStickerPackId = packId,
                interactStickerId = stickerId,
            )
        }
    }

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray = FetchFaceDetailReq(
        emojiId = payload.emojiId,
        qzoneCode = payload.qzoneCode,
        emojiInfo = FetchFaceDetailReq.EmojiInfo(
            idType = payload.idType,
            emojiId = payload.emojiId,
            qzoneCode = payload.qzoneCode,
            interactEmojiId = if (payload.interactStickerPackId != null && payload.interactStickerId != null) {
                FetchFaceDetailReq.InteractEmojiId(
                    interactStickerPackId = payload.interactStickerPackId,
                    interactStickerId = payload.interactStickerId,
                )
            } else {
                null
            },
        ),
    ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): SystemFaceDetailResult {
        val resp = payload.pbDecode<FetchFaceDetailResp>()
        return SystemFaceDetailResult(
            face = resp.emoji?.takeIf { it.qSid.isNotEmpty() }?.toFaceDetail(),
            needRefreshPanel = resp.needRefreshPanel != 0L,
        )
    }
}
