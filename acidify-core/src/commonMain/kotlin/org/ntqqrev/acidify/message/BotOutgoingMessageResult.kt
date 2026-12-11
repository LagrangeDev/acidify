package org.ntqqrev.acidify.message

import kotlin.js.JsExport

/**
 * 发送消息的结果
 * @param sequence 消息序列号
 * @param sendTime 消息的 Unix 时间戳（秒）
 * @param forwardResId 若发送的消息包含合并转发，则为服务端返回的根合并转发 `resId`，否则为 `null`
 */
@JsExport
data class BotOutgoingMessageResult internal constructor(
    val sequence: Long,
    val sendTime: Long,
    val forwardResId: String? = null,
)