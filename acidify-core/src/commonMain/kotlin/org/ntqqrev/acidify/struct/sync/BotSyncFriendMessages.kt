package org.ntqqrev.acidify.struct.sync

import org.ntqqrev.acidify.message.BotIncomingMessage
import kotlin.js.JsExport

/**
 * 批量补拉私聊消息（`C2cMsgPush`）返回的单个会话消息批次
 *
 * @property peerUin 对端 QQ 号（无法解析时为 `0`）
 * @property peerUid 对端 UID
 * @property messages 已解析的消息列表（按序列号升序）
 */
@JsExport
data class BotSyncFriendMessages internal constructor(
    val peerUin: Long,
    val peerUid: String,
    val messages: List<BotIncomingMessage>,
)
