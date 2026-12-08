package org.ntqqrev.acidify.struct

import kotlinx.serialization.Serializable
import kotlin.js.JsExport

/**
 * 当前账号已添加的市场表情包（套图）条目
 * @property emojiPackageId 市场表情包（套图）ID
 * @property name 表情包名称
 * @property expireTime 过期时间（Unix 时间戳，秒；`0` 表示无过期时间或服务端未下发）
 * @property flags 服务端标志位
 * @property wordingId 提示文案 ID
 * @property tabType 表情包标签页类型
 * @property isHide 是否在底部表情栏中隐藏
 */
@JsExport
@Serializable
data class BotMarketFacePackage internal constructor(
    val emojiPackageId: Int,
    val name: String,
    val expireTime: Long,
    val flags: Int,
    val wordingId: Int,
    val tabType: MarketFaceTabType,
    val isHide: Boolean,
)
