package org.ntqqrev.acidify.struct.sync

import kotlinx.serialization.Serializable
import kotlin.js.JsExport

/**
 * 批量补拉私聊消息的单个好友区间参数
 *
 * @property friendUin 好友 QQ 号
 * @property beginSeq 起始消息序列号（含）
 * @property endSeq 结束消息序列号（含）
 */
@JsExport
@Serializable
data class BotFriendSyncRange(
    val friendUin: Long,
    val beginSeq: Long,
    val endSeq: Long,
)
