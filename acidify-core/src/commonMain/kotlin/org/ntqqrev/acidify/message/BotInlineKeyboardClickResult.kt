package org.ntqqrev.acidify.message

import kotlin.js.JsExport

/**
 * 点击 Inline Keyboard 回调按钮的结果
 * @property status 业务状态码，`0` 表示成功
 * @property promptText 服务端返回的提示文案（Toast）
 * @property promptType 提示类型
 * @property promptIcon 提示图标类型
 */
@JsExport
data class BotInlineKeyboardClickResult internal constructor(
    val status: Int,
    val promptText: String,
    val promptType: Int,
    val promptIcon: Int,
)
