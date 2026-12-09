package org.ntqqrev.acidify.struct.sync

import org.ntqqrev.acidify.struct.BotPinnedChats
import kotlin.js.JsExport

/**
 * 一次 `SsoInfoSync` + `InfoSyncPush` / `PushParams` 同步的完整聚合结果
 *
 * @property cursor 更新后的同步游标，调用方在完成落库后应持久化该游标
 * @property groupNodes 活跃群会话节点列表
 * @property groupMessages 首屏随包下发的群消息列表
 * @property friendSessions 首屏随包下发的私聊会话节点与消息列表
 * @property pinnedChats 服务端置顶会话列表（未请求或服务端未下发时为 `null`）
 * @property onlineDevices 当前账号在线设备列表（来自 `PushParams`）
 * @property suggestSyncInterval 服务端建议的最小下次同步间隔（秒）
 * @property groupReplenishLimit 服务端允许额外补拉的群数量上限
 * @property friendListSmallSeq 服务端好友列表小版本号
 * @property friendListBigSeq 服务端好友列表大版本号
 * @property groupMsgStorageTime 服务端群消息云端保留时长
 */
@JsExport
data class BotInfoSyncResult internal constructor(
    val cursor: BotSyncCursor,
    val groupNodes: List<BotSyncGroupNode>,
    val groupMessages: List<BotSyncGroupMessages>,
    val friendSessions: List<BotSyncFriendSession>,
    val pinnedChats: BotPinnedChats?,
    val onlineDevices: List<BotOnlineDevice>,
    val suggestSyncInterval: Int,
    val groupReplenishLimit: Int,
    val friendListSmallSeq: Int,
    val friendListBigSeq: Int,
    val groupMsgStorageTime: Long,
)
