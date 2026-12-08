package org.ntqqrev.acidify.struct

import kotlinx.serialization.Serializable
import kotlin.js.JsExport

/**
 * 收藏表情夹中的表情条目（包含普通自定义收藏图片与收藏的单个市场表情）
 * @property url 收藏表情的直链 URL
 * @property resId 服务端漫游资源 ID
 * @property md5 表情文件 MD5（若 `resId` 非标准 7 段格式则为空字符串）
 * @property isMarketFace 是否为收藏的单个市场表情
 * @property emojiPackageId 若为市场表情，其所属套图 ID；否则为 `null`
 * @property emojiId 若为市场表情，其唯一 ID（十六进制字符串）；否则为 `null`
 */
@JsExport
@Serializable
data class BotCustomFace internal constructor(
    val url: String,
    val resId: String,
    val md5: String,
    val isMarketFace: Boolean,
    val emojiPackageId: Int?,
    val emojiId: String?,
)
