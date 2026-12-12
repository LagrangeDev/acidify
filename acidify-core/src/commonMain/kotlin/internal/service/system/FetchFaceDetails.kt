package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.proto.oidb.FetchFaceDetailsReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchFaceDetailsResp
import org.ntqqrev.acidify.internal.service.NoInputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.face.FaceDetail

internal object FetchFaceDetails : NoInputOidbService<List<FaceDetail>>(0x9154, 1) {
    override fun buildOidb(ctx: ServiceContext, payload: Unit): ByteArray = FetchFaceDetailsReq(
        field1 = 0,
        field2 = 7,
        field3 = "0",
    ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): List<FaceDetail> {
        val resp = payload.pbDecode<FetchFaceDetailsResp>()

        val common = resp.commonFace
            .emojiList
            .flatMap { it.emojiDetail }
            .map { it.toFaceDetail() }

        val big = resp.specialBigFace
            .emojiList
            .flatMap { it.emojiDetail }
            .map { it.toFaceDetail() }

        val magic = resp.specialMagicFace
            .field1
            .emojiList
            .map { it.toFaceDetail() }

        return common + big + magic
    }

    internal fun FetchFaceDetailsResp.Emoji.toFaceDetail() = FaceDetail(
        qSid = qSid,
        qDes = qDes,
        emCode = emCode,
        qCid = qCid,
        aniStickerType = aniStickerType,
        aniStickerPackId = aniStickerPackId,
        aniStickerId = aniStickerId,
        baseUrl = url.baseUrl,
        advUrl = url.advUrl,
        emojiNameAlias = emojiNameAlias,
        aniStickerWidth = aniStickerWidth,
        aniStickerHeight = aniStickerHeight,
    )
}
