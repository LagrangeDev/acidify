package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.proto.oidb.FetchFaceDetailsReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchFaceDetailsResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.face.*

internal object FetchFaceDetails : OidbService<FetchFaceDetails.Req, SystemFaceCatalog>(0x9154, 1) {
    internal class Req(
        val pullMoment: Int = SystemFacePullMoment.REINSTALL.value,
        val pullType: Int = 7,
        val expKey: String? = null,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray = FetchFaceDetailsReq(
        pullMoment = payload.pullMoment,
        pullType = payload.pullType,
        field3 = 0,
        expInfo = payload.expKey?.takeIf { it.isNotEmpty() }?.let {
            FetchFaceDetailsReq.ExpInfo(expQqfaceEmojiTabExpKey = it)
        },
    ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): SystemFaceCatalog {
        val resp = payload.pbDecode<FetchFaceDetailsResp>()
        return SystemFaceCatalog(
            normalPanel = resp.normalPanel.toSystemFacePanel(SystemFacePanelCategory.NORMAL),
            superPanel = resp.superPanel.toSystemFacePanel(SystemFacePanelCategory.SUPER),
            redHeartPanel = resp.redHeartPanel.toSystemFacePanel(SystemFacePanelCategory.RED_HEART),
        )
    }

    private fun FetchFaceDetailsResp.PanelResult.toSystemFacePanel(
        category: SystemFacePanelCategory,
    ) = SystemFacePanel(
        category = category,
        groups = emojiList.map { it.toSystemFaceGroup() },
        baseUrl = resourceUrl.baseUrl,
        advUrl = resourceUrl.advUrl,
    )

    private fun FetchFaceDetailsResp.EmojiList.toSystemFaceGroup() = SystemFaceGroup(
        groupName = emojiPackName,
        emojis = emojiDetail.map { it.toFaceDetail() },
        extButton = extButton?.toSystemFaceExtButton(),
        startTime = startTime,
        endTime = endTime,
        groupType = SystemFaceGroupType.from(groupType),
    )

    private fun FetchFaceDetailsResp.ExtButtonInfo.toSystemFaceExtButton() = SystemFaceExtButton(
        enableButton = enableButton != 0L,
        iconUrl = iconUrl,
        iconScheme = iconScheme,
        maxLineLength = maxLineLength,
    )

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
        isHide = isHide != 0L,
        startTime = startTime,
        endTime = endTime,
        interactStickerPackId = interactStickerPackId,
        interactStickerId = interactStickerId,
    )
}
