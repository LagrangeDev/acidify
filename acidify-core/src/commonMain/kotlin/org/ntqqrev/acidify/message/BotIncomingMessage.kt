package org.ntqqrev.acidify.message

import org.ntqqrev.acidify.internal.proto.message.CommonMessage
import org.ntqqrev.acidify.struct.GroupMemberRole
import kotlin.js.JsExport

/**
 * 接收消息
 * @property scene 消息场景
 * @property peerUin 消息来源的 uin。
 * 对于[好友消息][MessageScene.FRIEND]，为好友的 QQ 号；
 * 对于[群聊消息][MessageScene.GROUP]，为群号。
 * @property peerUid 消息来源的 uid。
 * 对于[好友消息][MessageScene.FRIEND]，为好友的 uid；
 * 对于[群聊消息][MessageScene.GROUP]，为群号经过 [Long.toString] 的结果。
 * @property sequence 消息序列号
 * @property timestamp 消息发送的 Unix 事件戳（秒）
 * @property senderUin 发送者的 QQ 号
 * @property senderUid 发送者的 uid
 * @property random 透传的随机数
 * @property clientSequence 透传的客户端序列号
 * @property messageUid 消息的全局唯一 ID
 * @property segments 消息内容
 * @property extraInfo 群消息的附加信息，可用于刷新群昵称、群头衔等
 * @property reactions 消息的表情回应统计，主要在拉取群历史消息时由服务端附带
 * @property inlineKeyboard 消息附带的 Inline Keyboard（交互按钮面板）
 */
@JsExport
data class BotIncomingMessage internal constructor(
    val scene: MessageScene,
    val peerUin: Long,
    val peerUid: String,
    val sequence: Long,
    val timestamp: Long,
    val senderUin: Long,
    val senderUid: String,
    val clientSequence: Long,
    val random: Int,
    val messageUid: Long,
    val segments: List<BotIncomingSegment>,
    val extraInfo: ExtraInfo? = null,
    val reactions: List<Reaction> = emptyList(),
    val inlineKeyboard: BotInlineKeyboard? = null,
) {
    internal lateinit var raw: CommonMessage

    /**
     * @property nick 发送者的昵称
     * @property groupCard 发送者的群名片
     * @property specialTitle 发送者的群头衔
     */
    data class ExtraInfo internal constructor(
        val nick: String,
        val groupCard: String,
        val role: GroupMemberRole,
        val specialTitle: String,
        val level: Int,
    )

    /**
     * 消息的表情回应统计
     * @property faceId 表情 ID（QQ 表情 ID 或系统 Emoji 码点字符串）
     * @property type 表情的类型，分为 `1`（QQ 表情）和 `2`（系统 Emoji）两种
     * @property count 添加该回应的人数
     * @property isAdded 当前账号是否已添加该回应
     */
    data class Reaction internal constructor(
        val faceId: String,
        val type: Int,
        val count: Int,
        val isAdded: Boolean,
    )
}
