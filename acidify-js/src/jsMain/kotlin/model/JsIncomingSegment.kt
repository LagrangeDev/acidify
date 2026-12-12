package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.message.IncomingSegment

@JsExport
@JsName("UrlRichInfo")
public class JsUrlRichInfo internal constructor(
    public val title: String,
    public val desc: String,
    public val icon: String,
    public val isDefaultPicture: Boolean,
)

@JsExport
@JsName("IncomingSegment")
public class JsIncomingSegment internal constructor(
    public val type: String,
    public val text: String? = null,
    public val urlRichInfo: JsUrlRichInfo? = null,
    public val uin: Long? = null,
    public val uid: String? = null,
    public val name: String? = null,
    public val faceId: Int? = null,
    public val summary: String? = null,
    public val isLarge: Boolean? = null,
    public val sequence: Long? = null,
    public val senderUin: Long? = null,
    public val senderName: String? = null,
    public val timestamp: Long? = null,
    public val segments: Array<JsIncomingSegment>? = null,
    public val fileId: String? = null,
    public val width: Int? = null,
    public val height: Int? = null,
    public val subType: String? = null,
    public val duration: Int? = null,
    public val thumbFileId: String? = null,
    public val fileName: String? = null,
    public val fileSize: Long? = null,
    public val fileHash: String? = null,
    public val resId: String? = null,
    public val title: String? = null,
    public val preview: Array<String>? = null,
    public val url: String? = null,
    public val emojiId: String? = null,
    public val emojiPackageId: Int? = null,
    public val key: String? = null,
    public val appName: String? = null,
    public val jsonPayload: String? = null,
    public val content: String? = null,
)

internal fun IncomingSegment.toJs(): JsIncomingSegment = when (this) {
    is IncomingSegment.Text -> JsIncomingSegment(
        type = "text",
        text = text,
        urlRichInfo = urlRichInfo?.let {
            JsUrlRichInfo(
                title = it.title,
                desc = it.desc,
                icon = it.icon,
                isDefaultPicture = it.isDefaultPicture,
            )
        },
    )

    is IncomingSegment.Mention -> JsIncomingSegment(
        type = "mention",
        uin = uin,
        uid = uid,
        name = name,
    )

    is IncomingSegment.Face -> JsIncomingSegment(
        type = "face",
        faceId = faceId,
        summary = summary,
        isLarge = isLarge,
    )

    is IncomingSegment.Reply -> JsIncomingSegment(
        type = "reply",
        sequence = sequence,
        senderUin = senderUin,
        senderName = senderName,
        timestamp = timestamp,
        segments = segments.map { it.toJs() }.toTypedArray(),
    )

    is IncomingSegment.Image -> JsIncomingSegment(
        type = "image",
        fileId = fileId,
        width = width,
        height = height,
        subType = subType.toJs(),
        summary = summary,
    )

    is IncomingSegment.Record -> JsIncomingSegment(
        type = "record",
        fileId = fileId,
        duration = duration,
    )

    is IncomingSegment.Video -> JsIncomingSegment(
        type = "video",
        fileId = fileId,
        duration = duration,
        width = width,
        height = height,
        thumbFileId = thumbFileId,
    )

    is IncomingSegment.File -> JsIncomingSegment(
        type = "file",
        fileId = fileId,
        fileName = fileName,
        fileSize = fileSize,
        fileHash = fileHash,
    )

    is IncomingSegment.Forward -> JsIncomingSegment(
        type = "forward",
        resId = resId,
        title = title,
        preview = preview.toTypedArray(),
        summary = summary,
    )

    is IncomingSegment.MarketFace -> JsIncomingSegment(
        type = "marketFace",
        url = url,
        summary = summary,
        emojiId = emojiId,
        emojiPackageId = emojiPackageId,
        key = key,
    )

    is IncomingSegment.LightApp -> JsIncomingSegment(
        type = "lightApp",
        appName = appName,
        jsonPayload = jsonPayload,
    )

    is IncomingSegment.Markdown -> JsIncomingSegment(
        type = "markdown",
        content = content,
    )
}
