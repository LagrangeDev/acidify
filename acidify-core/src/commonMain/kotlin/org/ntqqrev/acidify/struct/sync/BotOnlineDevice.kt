package org.ntqqrev.acidify.struct.sync

import kotlinx.serialization.Serializable
import kotlin.js.JsExport

/**
 * 当前账号的在线设备条目（来自 `PushParams`）
 *
 * @property instanceId 实例 ID
 * @property clientType 客户端类型
 * @property newClientType 新版客户端类型
 * @property platformId 平台 ID
 * @property state 在线状态值
 * @property lockStatus 锁屏状态
 * @property deviceName 设备名称
 * @property subInfo 设备附加描述
 */
@JsExport
@Serializable
data class BotOnlineDevice internal constructor(
    val instanceId: Int,
    val clientType: Int,
    val newClientType: Int,
    val platformId: Int,
    val state: Int,
    val lockStatus: Int,
    val deviceName: String,
    val subInfo: String,
)
