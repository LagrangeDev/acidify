package org.ntqqrev.acidify.struct.sync

import kotlinx.serialization.Serializable
import kotlin.js.JsExport

/**
 * 批量补拉群消息的单个群区间参数
 *
 * @property groupUin 群号
 * @property beginSeq 起始消息序列号（含）
 * @property endSeq 结束消息序列号（含）
 */
@JsExport
@Serializable
data class BotGroupSyncRange(
    val groupUin: Long,
    val beginSeq: Long,
    val endSeq: Long,
)
