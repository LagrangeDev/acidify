package org.ntqqrev.acidify.event

import kotlin.js.JsExport

/**
 * 好友消息已读同步事件（来自其他客户端的已读上报）
 * @property userUin 好友 QQ 号
 * @property userUid 好友 uid
 * @property readSeq 服务端同步的已读消息序列号；若由旧版客户端仅按时间上报，可能为 `0`
 * @property readTime 服务端同步的最后已读时间戳（Unix 秒）
 */
@JsExport
data class FriendMessageReadEvent internal constructor(
    val userUin: Long,
    val userUid: String,
    val readSeq: Long,
    val readTime: Long,
) : AcidifyEvent
