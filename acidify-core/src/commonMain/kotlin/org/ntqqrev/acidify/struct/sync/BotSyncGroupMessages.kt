package org.ntqqrev.acidify.struct.sync

import org.ntqqrev.acidify.message.BotIncomingMessage
import kotlin.js.JsExport

/**
 * 单个群在同步推送中下发的消息批次（来自 `InfoSyncPush` 或 `GroupMsgPush`）
 *
 * @property groupUin 群号
 * @property beginSeq 服务端本次下发起始序列号
 * @property endSeq 服务端本次下发结束序列号
 * @property messages 已解析的消息列表（按序列号升序）
 */
@JsExport
data class BotSyncGroupMessages internal constructor(
    val groupUin: Long,
    val beginSeq: Long,
    val endSeq: Long,
    val messages: List<BotIncomingMessage>,
)
