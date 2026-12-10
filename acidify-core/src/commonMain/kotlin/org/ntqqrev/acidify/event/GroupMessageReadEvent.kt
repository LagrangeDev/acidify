package org.ntqqrev.acidify.event

import kotlin.js.JsExport

/**
 * 群消息已读同步事件（来自其他客户端的已读上报）
 * @property groupUin 群号
 * @property readSeq 服务端同步的已读消息序列号
 */
@JsExport
data class GroupMessageReadEvent internal constructor(
    val groupUin: Long,
    val readSeq: Long,
) : AcidifyEvent
