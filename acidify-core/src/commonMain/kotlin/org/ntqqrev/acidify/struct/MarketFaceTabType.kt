package org.ntqqrev.acidify.struct

import kotlinx.serialization.Serializable
import kotlin.js.JsExport

/**
 * 市场表情包标签页类型枚举
 */
@JsExport
@Serializable
enum class MarketFaceTabType(val value: Int) {
    /** 普通市场表情包 */
    NORMAL(0),

    /** 魔法表情包 */
    MAGIC(3),

    /** 小表情包 */
    SMALL(4),

    /** H5 魔法表情包 */
    H5_MAGIC(5),

    /** 官方表情包 */
    OFFICIAL(6),

    /** 未知类型 */
    UNKNOWN(-1);

    companion object {
        fun from(value: Int): MarketFaceTabType {
            return entries.firstOrNull { it.value == value } ?: UNKNOWN
        }
    }
}
