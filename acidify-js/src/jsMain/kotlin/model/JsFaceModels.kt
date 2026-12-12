package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.face.CustomFace
import org.ntqqrev.acidify.model.face.FaceDetail
import org.ntqqrev.acidify.model.face.MarketFace
import org.ntqqrev.acidify.model.face.MarketFacePackage

@JsExport
@JsName("FaceDetail")
public class JsFaceDetail(
    public val qSid: String,
    public val qDes: String,
    public val emCode: String = "",
    public val qCid: Int = 0,
    public val aniStickerType: Int = 0,
    public val aniStickerPackId: Int = 0,
    public val aniStickerId: Int = 0,
    public val baseUrl: String = "",
    public val advUrl: String = "",
    public val emojiNameAlias: Array<String> = emptyArray(),
    public val aniStickerWidth: Int = 0,
    public val aniStickerHeight: Int = 0,
)

@JsExport
@JsName("CustomFace")
public class JsCustomFace internal constructor(
    public val url: String,
    public val resId: String,
    public val md5: String,
    public val isMarketFace: Boolean,
    public val emojiPackageId: Int?,
    public val emojiId: String?,
)

@JsExport
@JsName("MarketFace")
public class JsMarketFace internal constructor(
    public val emojiPackageId: Int,
    public val emojiId: String,
    public val name: String,
    public val key: String,
    public val width: Int,
    public val height: Int,
    public val isApng: Boolean,
    public val url: String,
)

@JsExport
@JsName("MarketFacePackage")
public class JsMarketFacePackage internal constructor(
    public val emojiPackageId: Int,
    public val name: String,
    public val expireTime: Long,
    public val flags: Int,
    public val wordingId: Int,
    public val tabType: String,
    public val isHide: Boolean,
)

internal fun FaceDetail.toJs(): JsFaceDetail = JsFaceDetail(
    qSid = qSid,
    qDes = qDes,
    emCode = emCode,
    qCid = qCid,
    aniStickerType = aniStickerType,
    aniStickerPackId = aniStickerPackId,
    aniStickerId = aniStickerId,
    baseUrl = baseUrl,
    advUrl = advUrl,
    emojiNameAlias = emojiNameAlias.toTypedArray(),
    aniStickerWidth = aniStickerWidth,
    aniStickerHeight = aniStickerHeight,
)

internal fun JsFaceDetail.toKotlin(): FaceDetail = FaceDetail(
    qSid = qSid,
    qDes = qDes,
    emCode = emCode,
    qCid = qCid,
    aniStickerType = aniStickerType,
    aniStickerPackId = aniStickerPackId,
    aniStickerId = aniStickerId,
    baseUrl = baseUrl,
    advUrl = advUrl,
    emojiNameAlias = emojiNameAlias.toList(),
    aniStickerWidth = aniStickerWidth,
    aniStickerHeight = aniStickerHeight,
)

internal fun CustomFace.toJs(): JsCustomFace = JsCustomFace(
    url = url,
    resId = resId,
    md5 = md5,
    isMarketFace = isMarketFace,
    emojiPackageId = emojiPackageId,
    emojiId = emojiId,
)

internal fun MarketFace.toJs(): JsMarketFace = JsMarketFace(
    emojiPackageId = emojiPackageId,
    emojiId = emojiId,
    name = name,
    key = key,
    width = width,
    height = height,
    isApng = isApng,
    url = url,
)

internal fun MarketFacePackage.toJs(): JsMarketFacePackage = JsMarketFacePackage(
    emojiPackageId = emojiPackageId,
    name = name,
    expireTime = expireTime,
    flags = flags,
    wordingId = wordingId,
    tabType = tabType.toJs(),
    isHide = isHide,
)
