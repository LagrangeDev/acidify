package org.ntqqrev.acidify.struct.sync

import org.ntqqrev.acidify.message.BotIncomingMessage
import kotlin.js.JsExport

/**
 * `InfoSyncPush` 下发的单个私聊/临时会话节点及首屏消息
 *
 * @property peerUin 对端 QQ 号
 * @property peerUid 对端 UID
 * @property lastMsgSeq 服务端最新消息序列号
 * @property lastMsgTime 最新消息时间戳（Unix 秒）
 * @property lastReadSeq 服务端已读游标序列号
 * @property lastReadTime 服务端最后已读时间戳（Unix 秒）
 * @property isComplete 首屏消息是否已给全；为 `false` 时存在更早离线消息缺口，可调用批量补拉或历史消息接口
 * @property c2cType 私聊会话类型（`0` 为普通好友）
 * @property serviceType 临时会话业务子类型
 * @property messages 本次首屏下发的消息列表（按序列号升序）
 */
@JsExport
data class BotSyncFriendSession internal constructor(
    val peerUin: Long,
    val peerUid: String,
    val lastMsgSeq: Long,
    val lastMsgTime: Long,
    val lastReadSeq: Long,
    val lastReadTime: Long,
    val isComplete: Boolean,
    val c2cType: Int,
    val serviceType: Int,
    val messages: List<BotIncomingMessage>,
)
