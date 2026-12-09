package org.ntqqrev.acidify.js

import org.ntqqrev.acidify.common.MediaSource
import org.ntqqrev.acidify.message.BotOutgoingMessageBuilder
import org.ntqqrev.acidify.message.ImageFormat
import org.ntqqrev.acidify.message.ImageSubType

@JsExport
@JsName("BotOutgoingMessageBuilder")
@AcidifyJsWrapper
class JsBotOutgoingMessageBuilder internal constructor(
    private val underlying: BotOutgoingMessageBuilder
) {
    fun text(text: String) {
        underlying.text(text)
    }

    fun mention(uin: Long?, name: String) {
        underlying.mention(uin, name)
    }

    fun face(faceId: Int, isLarge: Boolean = false) {
        underlying.face(faceId, isLarge)
    }

    fun reply(sequence: Long) {
        underlying.reply(sequence)
    }

    fun image(
        raw: ByteArray,
        format: ImageFormat,
        width: Int,
        height: Int,
        subType: ImageSubType = ImageSubType.NORMAL,
        summary: String = "[图片]"
    ) {
        underlying.image(raw, format, width, height, subType, summary)
    }

    fun imageFromSource(
        raw: MediaSource,
        format: ImageFormat,
        width: Int,
        height: Int,
        subType: ImageSubType = ImageSubType.NORMAL,
        summary: String = "[图片]"
    ) {
        underlying.image(raw, format, width, height, subType, summary)
    }

    fun record(
        rawSilk: ByteArray,
        duration: Long
    ) {
        underlying.record(rawSilk, duration)
    }

    fun recordFromSource(
        rawSilk: MediaSource,
        duration: Long
    ) {
        underlying.record(rawSilk, duration)
    }

    fun video(
        raw: ByteArray,
        width: Int,
        height: Int,
        duration: Long,
        thumb: ByteArray,
        thumbFormat: ImageFormat,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ) {
        underlying.video(raw, width, height, duration, thumb, thumbFormat, onProgress)
    }

    fun videoFromSource(
        raw: MediaSource,
        width: Int,
        height: Int,
        duration: Long,
        thumb: MediaSource,
        thumbFormat: ImageFormat,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ) {
        underlying.video(raw, width, height, duration, thumb, thumbFormat, onProgress)
    }

    fun forward(block: (JsBotForwardBlockBuilder) -> Unit) {
        underlying.forward {
            val jsBuilder = JsBotForwardBlockBuilder(this)
            block(jsBuilder)
        }
    }

    fun marketFace(
        emojiId: String,
        emojiPackageId: Int,
        key: String,
        summary: String = "[商城表情]",
    ) {
        underlying.marketFace(emojiId, emojiPackageId, key, summary)
    }

    fun lightApp(jsonPayload: String) {
        underlying.lightApp(jsonPayload)
    }

    fun lightAppFromJsObject(jsObject: dynamic) {
        underlying.lightApp(JSON.stringify(jsObject))
    }
}