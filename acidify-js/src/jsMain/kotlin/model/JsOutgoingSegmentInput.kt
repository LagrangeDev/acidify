package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.js.spi.JsMediaSource
import org.ntqqrev.acidify.js.spi.asKotlin
import org.ntqqrev.acidify.model.message.ImageSubType
import org.ntqqrev.acidify.model.message.OutgoingSegment
import org.ntqqrev.acidify.spi.MediaSource.Companion.toMediaSource
import kotlin.time.Clock

@JsExport
@JsName("OutgoingForwardNodeInput")
public external interface JsOutgoingForwardNodeInput {
    public val senderUin: Long
    public val senderName: String
    public val segments: Array<JsOutgoingSegmentInput>
    public val timestamp: Long?
    public val senderUid: String?
    public val avatarUrl: String?
    public val sourceGroupUin: Long?
}

@JsExport
@JsName("OutgoingSegmentInput")
public external interface JsOutgoingSegmentInput {
    public val type: String
    public val text: String?
    public val uin: Long?
    public val name: String?
    public val faceId: Int?
    public val isLarge: Boolean?
    public val sequence: Long?
    public val raw: JsMediaSource?
    public val data: ByteArray?
    public val format: String?
    public val width: Int?
    public val height: Int?
    public val subType: String?
    public val summary: String?
    public val rawSilk: JsMediaSource?
    public val duration: Long?
    public val thumb: JsMediaSource?
    public val thumbData: ByteArray?
    public val thumbFormat: String?
    public val onProgress: ((Long, Long) -> Unit)?
    public val nodes: Array<JsOutgoingForwardNodeInput>?
    public val title: String?
    public val preview: Array<String>?
    public val prompt: String?
    public val emojiId: String?
    public val emojiPackageId: Int?
    public val key: String?
    public val jsonPayload: String?
}

internal fun JsOutgoingSegmentInput.toKotlin(): OutgoingSegment = when (type) {
    "text" -> OutgoingSegment.Text(
        text = requireNotNull(text) { "text is required for text segment" },
    )

    "mention" -> OutgoingSegment.Mention(
        uin = uin,
        name = requireNotNull(name) { "name is required for mention segment" },
    )

    "face" -> OutgoingSegment.Face(
        faceId = requireNotNull(faceId) { "faceId is required for face segment" },
        isLarge = isLarge ?: false,
    )

    "reply" -> OutgoingSegment.Reply(
        sequence = requireNotNull(sequence) { "sequence is required for reply segment" },
    )

    "image" -> {
        val source = raw?.asKotlin() ?: data?.toMediaSource()
            ?: throw IllegalArgumentException("image segment requires raw or data")
        val resolvedFormat = requireNotNull(format) { "format is required for image segment" }.toImageFormat()
        OutgoingSegment.Image(
            raw = source,
            format = resolvedFormat,
            width = requireNotNull(width) { "width is required for image segment" },
            height = requireNotNull(height) { "height is required for image segment" },
            subType = subType?.toImageSubType() ?: ImageSubType.NORMAL,
            summary = summary ?: "[图片]",
        )
    }

    "record" -> {
        val source = rawSilk?.asKotlin() ?: data?.toMediaSource()
            ?: throw IllegalArgumentException("record segment requires rawSilk or data")
        OutgoingSegment.Record(
            rawSilk = source,
            duration = requireNotNull(duration) { "duration is required for record segment" },
        )
    }

    "video" -> {
        val videoSource = raw?.asKotlin() ?: data?.toMediaSource()
            ?: throw IllegalArgumentException("video segment requires raw or data")
        val thumbSource = thumb?.asKotlin() ?: thumbData?.toMediaSource()
            ?: throw IllegalArgumentException("video segment requires thumb or thumbData")
        val resolvedThumbFormat =
            requireNotNull(thumbFormat) { "thumbFormat is required for video segment" }.toImageFormat()
        OutgoingSegment.Video(
            raw = videoSource,
            width = requireNotNull(width) { "width is required for video segment" },
            height = requireNotNull(height) { "height is required for video segment" },
            duration = requireNotNull(duration) { "duration is required for video segment" },
            thumb = thumbSource,
            thumbFormat = resolvedThumbFormat,
            onProgress = onProgress,
        )
    }

    "forward" -> {
        val rawNodes = requireNotNull(nodes) { "nodes is required for forward segment" }
        val mappedNodes = rawNodes.map { node ->
            OutgoingSegment.Forward.Node(
                senderUin = node.senderUin,
                senderName = node.senderName,
                segments = node.segments.map { it.toKotlin() },
                timestamp = node.timestamp ?: Clock.System.now().epochSeconds,
                senderUid = node.senderUid,
                avatarUrl = node.avatarUrl,
                sourceGroupUin = node.sourceGroupUin,
            )
        }
        OutgoingSegment.Forward(
            nodes = mappedNodes,
            title = title ?: "群聊的聊天记录",
            preview = preview?.toList() ?: mappedNodes.take(4).map {
                it.senderName + ": " + it.segments.joinToString("")
            },
            summary = summary ?: "查看${mappedNodes.size}条转发消息",
            prompt = prompt ?: "[聊天记录]",
        )
    }

    "marketFace" -> OutgoingSegment.MarketFace(
        emojiId = requireNotNull(emojiId) { "emojiId is required for marketFace segment" },
        emojiPackageId = requireNotNull(emojiPackageId) { "emojiPackageId is required for marketFace segment" },
        key = requireNotNull(key) { "key is required for marketFace segment" },
        summary = summary ?: "[商城表情]",
    )

    "lightApp" -> OutgoingSegment.LightApp(
        jsonPayload = requireNotNull(jsonPayload) { "jsonPayload is required for lightApp segment" },
    )

    else -> throw IllegalArgumentException("Unsupported outgoing segment type: $type")
}
