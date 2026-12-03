package org.ntqqrev.acidify.event

import kotlin.js.JsExport

/**
 * 好友消息免打扰状态变更事件
 * @property userUin 好友 QQ 号
 * @property userUid 好友 uid
 * @property isDoNotDisturb 是否开启消息免打扰
 */
@JsExport
data class FriendDoNotDisturbChangeEvent internal constructor(
    val userUin: Long,
    val userUid: String,
    val isDoNotDisturb: Boolean,
) : AcidifyEvent
