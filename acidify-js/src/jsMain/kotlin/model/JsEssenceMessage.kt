package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.message.EssenceMessage
import org.ntqqrev.acidify.model.message.EssenceMessageResult
import org.ntqqrev.acidify.model.message.EssenceSegment

@JsExport
@JsName("EssenceSegment")
public class JsEssenceSegment internal constructor(
    public val type: String,
    public val text: String? = null,
    public val faceId: Int? = null,
    public val imageUrl: String? = null,
    public val thumbnailUrl: String? = null,
)

@JsExport
@JsName("EssenceMessage")
public class JsEssenceMessage internal constructor(
    public val groupUin: Long,
    public val messageSeq: Long,
    public val messageTime: Long,
    public val senderUin: Long,
    public val senderName: String,
    public val operatorUin: Long,
    public val operatorName: String,
    public val operationTime: Long,
    public val segments: Array<JsEssenceSegment>,
)

@JsExport
@JsName("EssenceMessageResult")
public class JsEssenceMessageResult internal constructor(
    public val messages: Array<JsEssenceMessage>,
    public val isEnd: Boolean,
)

internal fun EssenceSegment.toJs(): JsEssenceSegment = when (this) {
    is EssenceSegment.Text -> JsEssenceSegment(type = "text", text = text)
    is EssenceSegment.Face -> JsEssenceSegment(type = "face", faceId = faceId)
    is EssenceSegment.Image -> JsEssenceSegment(type = "image", imageUrl = imageUrl)
    is EssenceSegment.Video -> JsEssenceSegment(type = "video", thumbnailUrl = thumbnailUrl)
}

internal fun EssenceMessage.toJs(): JsEssenceMessage = JsEssenceMessage(
    groupUin = groupUin,
    messageSeq = messageSeq,
    messageTime = messageTime,
    senderUin = senderUin,
    senderName = senderName,
    operatorUin = operatorUin,
    operatorName = operatorName,
    operationTime = operationTime,
    segments = segments.map { it.toJs() }.toTypedArray(),
)

internal fun EssenceMessageResult.toJs(): JsEssenceMessageResult = JsEssenceMessageResult(
    messages = messages.map { it.toJs() }.toTypedArray(),
    isEnd = isEnd,
)
