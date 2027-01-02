package org.ntqqrev.acidify.bot.message

import org.ntqqrev.acidify.model.message.ImageFormat
import org.ntqqrev.acidify.model.message.ImageSubType
import org.ntqqrev.acidify.model.message.OutgoingSegment
import org.ntqqrev.acidify.spi.MediaSource
import org.ntqqrev.acidify.spi.MediaSource.Companion.toMediaSource

/**
 * DSL builder for constructing a list of [OutgoingSegment]s.
 */
@BotMessageDsl
public class OutgoingMessageBuilder {
    private val segmentsMut = mutableListOf<OutgoingSegment>()

    public val segments: List<OutgoingSegment>
        get() = segmentsMut.toList()

    public fun text(content: String) {
        segmentsMut += OutgoingSegment.Text(content)
    }

    public operator fun String.unaryPlus() {
        text(this)
    }

    public fun mention(uin: Long?, name: String) {
        segmentsMut += OutgoingSegment.Mention(uin, name)
    }

    public fun face(faceId: Int, isLarge: Boolean = false) {
        segmentsMut += OutgoingSegment.Face(faceId, isLarge)
    }

    public fun reply(sequence: Long) {
        segmentsMut += OutgoingSegment.Reply(sequence)
    }

    public fun reply(
        sequence: Long,
        senderUin: Long = 0L,
        senderName: String? = null,
        senderUid: String? = null,
        timestamp: Long = 0L,
        block: OutgoingMessageBuilder.() -> Unit,
    ) {
        val builder = OutgoingMessageBuilder().apply(block)
        segmentsMut += OutgoingSegment.Reply(
            sequence = sequence,
            quote = OutgoingSegment.Reply.Quote(
                senderUin = senderUin,
                senderName = senderName,
                senderUid = senderUid,
                timestamp = timestamp,
                segments = builder.segments,
            ),
        )
    }

    public fun image(
        source: MediaSource,
        format: ImageFormat,
        width: Int,
        height: Int,
        subType: ImageSubType = ImageSubType.NORMAL,
        summary: String = "[图片]",
    ) {
        segmentsMut += OutgoingSegment.Image(
            raw = source,
            format = format,
            width = width,
            height = height,
            subType = subType,
            summary = summary,
        )
    }

    public fun image(
        data: ByteArray,
        format: ImageFormat,
        width: Int,
        height: Int,
        subType: ImageSubType = ImageSubType.NORMAL,
        summary: String = "[图片]",
    ) {
        image(
            source = data.toMediaSource(),
            format = format,
            width = width,
            height = height,
            subType = subType,
            summary = summary,
        )
    }

    public fun record(
        source: MediaSource,
        durationSeconds: Int,
        waveform: List<Int>? = null,
    ) {
        record(source, durationSeconds.toLong(), waveform)
    }

    public fun record(
        source: MediaSource,
        durationSeconds: Long,
        waveform: List<Int>? = null,
    ) {
        segmentsMut += OutgoingSegment.Record(
            rawSilk = source,
            duration = durationSeconds,
            waveform = waveform,
        )
    }

    public fun record(
        data: ByteArray,
        durationSeconds: Int,
        waveform: List<Int>? = null,
    ) {
        record(data.toMediaSource(), durationSeconds.toLong(), waveform)
    }

    public fun record(
        data: ByteArray,
        durationSeconds: Long,
        waveform: List<Int>? = null,
    ) {
        record(data.toMediaSource(), durationSeconds, waveform)
    }

    public fun video(
        source: MediaSource,
        width: Int,
        height: Int,
        durationSeconds: Int,
        thumbnail: MediaSource,
        thumbnailFormat: ImageFormat,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ) {
        video(
            source = source,
            width = width,
            height = height,
            durationSeconds = durationSeconds.toLong(),
            thumbnail = thumbnail,
            thumbnailFormat = thumbnailFormat,
            onProgress = onProgress,
        )
    }

    public fun video(
        source: MediaSource,
        width: Int,
        height: Int,
        durationSeconds: Long,
        thumbnail: MediaSource,
        thumbnailFormat: ImageFormat,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ) {
        segmentsMut += OutgoingSegment.Video(
            raw = source,
            width = width,
            height = height,
            duration = durationSeconds,
            thumb = thumbnail,
            thumbFormat = thumbnailFormat,
            onProgress = onProgress,
        )
    }

    public fun video(
        data: ByteArray,
        width: Int,
        height: Int,
        durationSeconds: Int,
        thumbnail: ByteArray,
        thumbnailFormat: ImageFormat,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ) {
        video(
            source = data.toMediaSource(),
            width = width,
            height = height,
            durationSeconds = durationSeconds.toLong(),
            thumbnail = thumbnail.toMediaSource(),
            thumbnailFormat = thumbnailFormat,
            onProgress = onProgress,
        )
    }

    public fun video(
        data: ByteArray,
        width: Int,
        height: Int,
        durationSeconds: Long,
        thumbnail: ByteArray,
        thumbnailFormat: ImageFormat,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ) {
        video(
            source = data.toMediaSource(),
            width = width,
            height = height,
            durationSeconds = durationSeconds,
            thumbnail = thumbnail.toMediaSource(),
            thumbnailFormat = thumbnailFormat,
            onProgress = onProgress,
        )
    }

    public fun marketFace(
        emojiId: String,
        emojiPackageId: Int,
        key: String,
        summary: String = "[商城表情]",
    ) {
        segmentsMut += OutgoingSegment.MarketFace(
            emojiId = emojiId,
            emojiPackageId = emojiPackageId,
            key = key,
            summary = summary,
        )
    }

    public fun lightApp(jsonPayload: String) {
        segmentsMut += OutgoingSegment.LightApp(jsonPayload)
    }

    public fun forward(block: ForwardBlockBuilder.() -> Unit) {
        val builder = ForwardBlockBuilder().apply(block)
        val builtNodes = builder.nodes
        segmentsMut += OutgoingSegment.Forward(
            nodes = builtNodes,
            title = builder.title ?: "群聊的聊天记录",
            preview = builder.preview ?: builtNodes.take(4).map {
                it.senderName + ": " + it.segments.joinToString("")
            },
            summary = builder.summary ?: "查看${builtNodes.size}条转发消息",
            prompt = builder.prompt ?: "[聊天记录]",
        )
    }
}
