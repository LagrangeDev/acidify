package org.ntqqrev.acidify.struct.sync

import kotlinx.serialization.Serializable
import kotlin.js.JsExport

/**
 * RegisterProxy 增量消息同步游标，由调用方持久化并在下次调用 `syncInfo` 时回传。
 *
 * @property c2cCookie 上次同步返回的私聊同步 Cookie（十六进制字符串）；首次冷启动传 `null`
 * @property lastC2cCookie 上一次回溯用私聊同步 Cookie（十六进制字符串）；首次冷启动传 `null`
 * @property c2cLastMsgTime 本地已知最新的私聊消息时间戳（Unix 秒）；首次传 `0`
 * @property groupLastMsgTime 本地已知最新的群消息时间戳（Unix 秒）；首次传 `0`
 */
@JsExport
@Serializable
data class BotSyncCursor(
    val c2cCookie: String? = null,
    val lastC2cCookie: String? = null,
    val c2cLastMsgTime: Long = 0L,
    val groupLastMsgTime: Long = 0L,
)
