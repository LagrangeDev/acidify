package org.ntqqrev.acidify.message

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import org.ntqqrev.acidify.common.AcidifyDsl
import org.ntqqrev.acidify.common.MediaSource
import org.ntqqrev.acidify.common.MediaSource.Companion.toMediaSource
import kotlin.js.JsName
import kotlin.time.Clock

/**
 * 构建发送消息
 */
@AcidifyDsl
class BotOutgoingMessageBuilder {
    val segments = mutableListOf<BotOutgoingSegment>()

    /**
     * 添加文本消息段
     * @param text 文本内容
     */
    fun text(text: String) {
        segments.add(BotOutgoingSegment.Text(text))
    }

    /**
     * 添加提及（At）消息段
     * @param uin 被提及的用户的 QQ 号，为 `null` 表示提及了所有人（`@全体成员`）
     * @param name 被提及的用户的外显名称（仅在电脑端可见）
     */
    fun mention(uin: Long?, name: String) {
        segments.add(BotOutgoingSegment.Mention(uin, name))
    }

    /**
     * 添加表情消息段
     * @param faceId 表情 ID
     * @param isLarge 是否为超级表情
     */
    fun face(faceId: Int, isLarge: Boolean = false) {
        segments.add(BotOutgoingSegment.Face(faceId, isLarge))
    }

    /**
     * 添加回复消息段
     * @param sequence 被回复的消息的序列号
     */
    fun reply(sequence: Long) {
        segments.add(BotOutgoingSegment.Reply(sequence))
    }

    /**
     * 添加图片消息段
     * @param raw 图片数据
     * @param format 图片格式
     * @param width 图片宽度（像素）
     * @param height 图片高度（像素）
     * @param subType 图片子类型
     * @param summary 图片的文本描述
     */
    fun image(
        raw: MediaSource,
        format: ImageFormat,
        width: Int,
        height: Int,
        subType: ImageSubType = ImageSubType.NORMAL,
        summary: String = "[图片]"
    ) {
        segments.add(
            BotOutgoingSegment.Image(
                raw,
                format,
                width,
                height,
                subType,
                summary
            )
        )
    }

    fun image(
        raw: ByteArray,
        format: ImageFormat,
        width: Int,
        height: Int,
        subType: ImageSubType = ImageSubType.NORMAL,
        summary: String = "[图片]"
    ) = image(
        raw = raw.toMediaSource(),
        format = format,
        width = width,
        height = height,
        subType = subType,
        summary = summary,
    )

    /**
     * 添加语音消息段
     * @param rawSilk Silk 格式的语音数据
     * @param duration 语音时长（秒）
     */
    fun record(
        rawSilk: MediaSource,
        duration: Long
    ) {
        segments.add(BotOutgoingSegment.Record(rawSilk, duration))
    }

    fun record(
        rawSilk: ByteArray,
        duration: Long
    ) = record(rawSilk.toMediaSource(), duration)

    /**
     * 添加视频消息段
     * @param raw 视频数据
     * @param width 视频宽度（像素）
     * @param height 视频高度（像素）
     * @param duration 视频时长（秒）
     * @param thumb 视频缩略图数据
     * @param thumbFormat 视频缩略图格式
     * @param onProgress 视频上传进度回调，参数为已上传字节数和总字节数
     */
    fun video(
        raw: MediaSource,
        width: Int,
        height: Int,
        duration: Long,
        thumb: MediaSource,
        thumbFormat: ImageFormat,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ) {
        segments.add(
            BotOutgoingSegment.Video(
                raw,
                width,
                height,
                duration,
                thumb,
                thumbFormat,
                onProgress,
            )
        )
    }

    fun video(
        raw: ByteArray,
        width: Int,
        height: Int,
        duration: Long,
        thumb: ByteArray,
        thumbFormat: ImageFormat,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ) = video(
        raw = raw.toMediaSource(),
        width = width,
        height = height,
        duration = duration,
        thumb = thumb.toMediaSource(),
        thumbFormat = thumbFormat,
        onProgress = onProgress,
    )

    /**
     * 添加合并转发消息段
     * @param block 构建合并转发消息
     */
    inline fun forward(block: Forward.() -> Unit) {
        val forwardBuilder = Forward()
        forwardBuilder.block()
        segments.add(
            BotOutgoingSegment.Forward(
                nodes = forwardBuilder.nodes,
                title = forwardBuilder.title ?: "群聊的聊天记录",
                preview = forwardBuilder.preview ?: forwardBuilder.nodes.take(4).map {
                    it.senderName + ": " + it.segments.joinToString("")
                },
                summary = forwardBuilder.summary ?: "查看${forwardBuilder.nodes.size}条转发消息",
                prompt = forwardBuilder.prompt ?: "[聊天记录]",
            )
        )
    }

    @AcidifyDsl
    class Forward {
        val nodes = mutableListOf<BotOutgoingSegment.Forward.Node>()
        var title: String? = null
        var preview: List<String>? = null
        var summary: String? = null
        var prompt: String? = null

        /**
         * 添加一条合并转发消息节点
         * @param senderUin 该消息的发送者 QQ 号（无法获取或需隐私匿名时可传 `0L`）
         * @param senderName 该消息的发送者昵称
         * @param timestamp 该消息的 Unix 时间戳（秒）
         * @param senderUid 发送者 uid（可选，提供后优先用于服务端生成混淆头像）
         * @param avatarUrl 发送者混淆头像链接（可选，二次转发已有合并转发节点时透传）
         * @param sourceGroupUin 来源群号（可选，跨会话转发时用于从源群成员列表解析 `senderUid`）
         * @param block 构建该消息的内容
         */
        inline fun node(
            senderUin: Long,
            senderName: String,
            timestamp: Long = Clock.System.now().epochSeconds,
            senderUid: String? = null,
            avatarUrl: String? = null,
            sourceGroupUin: Long? = null,
            block: BotOutgoingMessageBuilder.() -> Unit
        ) {
            val messageBuilder = BotOutgoingMessageBuilder()
            messageBuilder.block()
            nodes.add(
                BotOutgoingSegment.Forward.Node(
                    senderUin = senderUin,
                    senderName = senderName,
                    segments = messageBuilder.segments,
                    timestamp = timestamp,
                    senderUid = senderUid,
                    avatarUrl = avatarUrl,
                    sourceGroupUin = sourceGroupUin,
                )
            )
        }
    }

    /**
     * 添加市场表情消息段
     * @param emojiId 市场表情的唯一 ID（十六进制字符串）
     * @param emojiPackageId 市场表情所属的套图 ID
     * @param key 市场表情的 key
     * @param summary 表情的文本描述
     */
    fun marketFace(
        emojiId: String,
        emojiPackageId: Int,
        key: String,
        summary: String = "[商城表情]",
    ) {
        segments.add(
            BotOutgoingSegment.MarketFace(
                emojiId = emojiId,
                emojiPackageId = emojiPackageId,
                key = key,
                summary = summary,
            )
        )
    }

    /**
     * 添加小程序消息段
     * @param jsonPayload 小程序消息的 JSON 负载
     */
    fun lightApp(jsonPayload: String) {
        segments.add(BotOutgoingSegment.LightApp(jsonPayload))
    }

    /**
     * 添加小程序消息段
     * @param jsonPayload 小程序消息的 JSON 负载
     */
    @JsName("lightAppFromJsonElem")
    fun lightApp(jsonPayload: JsonElement) = lightApp(Json.encodeToString(jsonPayload))

    /**
     * 通过构建 JSON 对象的方式添加小程序消息段
     * @param block 构建 JSON 对象
     */
    @JsName("lightAppFromJsonBuilder")
    inline fun lightApp(block: JsonObjectBuilder.() -> Unit) = lightApp(
        buildJsonObject {
            block()
        }
    )

    operator fun String.unaryPlus() = text(this)
}