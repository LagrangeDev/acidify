package org.ntqqrev.acidify.struct

import kotlinx.serialization.Serializable
import kotlin.js.JsExport

/**
 * 单张市场表情条目
 * @property emojiPackageId 所属市场表情包（套图）ID
 * @property emojiId 市场表情唯一 ID（十六进制字符串）
 * @property name 表情名称
 * @property key 发送或解密该市场表情所需的 key；若未拉取或服务端未返回则为空字符串
 * @property width 表情展示宽度
 * @property height 表情展示高度
 * @property isApng 是否为 APNG 动图
 * @property url 表情图片直链 URL
 */
@JsExport
@Serializable
data class BotMarketFace internal constructor(
    val emojiPackageId: Int,
    val emojiId: String,
    val name: String,
    val key: String,
    val width: Int,
    val height: Int,
    val isApng: Boolean,
    val url: String,
)
