package org.ntqqrev.acidify.struct

import kotlin.js.JsExport

/**
 * 群消息表情回应的用户信息
 * @property uin 用户的 QQ 号
 * @property nickname 服务端返回的昵称，可能为空字符串
 * @property avatarUrl 服务端返回的头像链接，可能为空字符串
 */
@JsExport
data class BotGroupMessageReactionUser internal constructor(
    val uin: Long,
    val nickname: String,
    val avatarUrl: String,
)
