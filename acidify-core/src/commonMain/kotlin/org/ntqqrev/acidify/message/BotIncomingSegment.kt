package org.ntqqrev.acidify.message

import kotlin.js.JsExport

/**
 * 接收消息段
 */
@JsExport
sealed class BotIncomingSegment {
    /**
     * 文本消息段
     * @property text 文本内容
     * @property urlRichInfo 链接预览富文本信息，仅在文本包含链接且服务端下发了预览信息时非空
     */
    data class Text internal constructor(
        val text: String,
        val urlRichInfo: UrlRichInfo? = null,
    ) : BotIncomingSegment() {
        override fun toString(): String = text

        /**
         * 链接预览富文本信息
         * @property title 链接标题
         * @property desc 链接摘要描述
         * @property icon 链接封面图 / 图标 URL
         * @property isDefaultPicture 是否为默认封面图
         */
        data class UrlRichInfo internal constructor(
            val title: String,
            val desc: String,
            val icon: String,
            val isDefaultPicture: Boolean,
        )
    }

    /**
     * 提及（At）消息段
     * @property uin 被提及的用户的 QQ 号，为 `null` 表示提及了所有人（`@全体成员`）
     * @property uid 被提及的用户的 UID，为 `null` 表示提及了所有人（`@全体成员`）
     * @property name 被提及的用户的名称，视情况有可能是昵称 / 备注 / 群名片 / `@全体成员`
     */
    data class Mention internal constructor(
        val uin: Long? = null,
        val uid: String? = null,
        val name: String,
    ) : BotIncomingSegment() {
        override fun toString(): String = name // already prefixed with '@'
    }

    /**
     * 表情消息段
     * @property faceId 表情 ID
     * @property summary 表情的文本描述
     * @property isLarge 是否为超级表情
     */
    data class Face internal constructor(
        val faceId: Int,
        val summary: String,
        val isLarge: Boolean,
    ) : BotIncomingSegment() {
        override fun toString(): String = summary
    }

    /**
     * 回复消息段
     * @property sequence 被回复的消息的序列号
     * @property senderUin 被回复的消息的发送者的 QQ 号
     * @property senderName 被回复的消息的发送者的名称，视情况有可能是昵称 / 备注 / 群名片，仅在合并转发中可以获取
     * @property timestamp 被回复的消息的 Unix 时间戳（秒）
     * @property segments 被回复的消息的内容
     */
    data class Reply internal constructor(
        val sequence: Long,
        val senderUin: Long,
        val senderName: String?,
        val timestamp: Long,
        val segments: List<BotIncomingSegment>,
    ) : BotIncomingSegment() {
        override fun toString(): String = "[引用消息]"
    }

    /**
     * 图片消息段
     * @property fileId 图片的文件 ID
     * @property width 图片的宽度
     * @property height 图片的高度
     * @property subType 图片子类型
     * @property summary 图片的文本描述
     */
    data class Image internal constructor(
        val fileId: String,
        val width: Int,
        val height: Int,
        val subType: ImageSubType,
        val summary: String,
    ) : BotIncomingSegment() {
        override fun toString(): String = summary
    }

    /**
     * 语音消息段
     * @property fileId 语音的文件 ID
     * @property duration 语音的时长（秒）
     */
    data class Record internal constructor(
        val fileId: String,
        val duration: Int,
    ) : BotIncomingSegment() {
        override fun toString(): String = "[语音 ${duration}s]"
    }

    /**
     * 视频消息段
     * @property fileId 视频的文件 ID
     * @property duration 视频的时长（秒）
     * @property width 视频的宽度
     * @property height 视频的高度
     * @property thumbFileId 视频封面缩略图的文件 ID，若消息中未携带独立封面 ID 则为 `null`
     */
    data class Video internal constructor(
        val fileId: String,
        val duration: Int,
        val width: Int,
        val height: Int,
        val thumbFileId: String? = null,
    ) : BotIncomingSegment() {
        override fun toString(): String = "[视频 ${width}x${height} ${duration}s]"
    }

    /**
     * 文件消息段
     * @property fileId 文件 ID
     * @property fileName 文件名称
     * @property fileSize 文件大小（字节）
     * @property fileHash 文件的 TriSHA1 哈希值，仅在私聊文件中存在
     */
    data class File internal constructor(
        val fileId: String,
        val fileName: String,
        val fileSize: Long,
        val fileHash: String? = null,
    ) : BotIncomingSegment() {
        override fun toString(): String = "[文件 $fileName]"
    }

    /**
     * 转发消息段
     * @property resId 转发消息的资源 ID
     * @property title 转发消息的标题，形如 `XXX的聊天记录`
     * @property preview 转发消息的预览文本列表，形如 `XXX: 你好！`
     * @property summary 转发消息的文本描述，形如 `查看1条转发消息`
     */
    data class Forward internal constructor(
        val resId: String,
        val title: String,
        val preview: List<String>,
        val summary: String,
    ) : BotIncomingSegment() {
        override fun toString(): String = "[转发消息]"
    }

    /**
     * 市场表情消息段
     * @property url 表情的图像 URL
     * @property summary 表情的文本描述
     * @property emojiId 市场表情的唯一 ID
     * @property emojiPackageId 市场表情所属的套图 ID
     * @property key 市场表情的 key
     */
    data class MarketFace internal constructor(
        val url: String,
        val summary: String,
        val emojiId: String,
        val emojiPackageId: Int,
        val key: String,
    ) : BotIncomingSegment() {
        override fun toString(): String = summary
    }

    /**
     * 小程序消息段
     * @property appName 小程序 App Name
     * @property jsonPayload 小程序的 JSON 负载
     */
    data class LightApp internal constructor(
        val appName: String,
        val jsonPayload: String,
    ) : BotIncomingSegment() {
        override fun toString(): String = "[卡片消息 $appName]"
    }

    /**
     * Markdown 消息段
     * @property content Markdown 内容
     */
    data class Markdown internal constructor(
        val content: String,
    ) : BotIncomingSegment() {
        override fun toString(): String = content
    }
}