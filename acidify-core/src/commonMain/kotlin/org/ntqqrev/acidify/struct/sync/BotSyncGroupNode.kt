package org.ntqqrev.acidify.struct.sync

import org.ntqqrev.acidify.struct.GroupMsgMask
import kotlin.js.JsExport

/**
 * `InfoSyncPush` 下发的单个群会话节点状态
 *
 * @property groupUin 群号
 * @property groupName 群名称
 * @property lastMsgSeq 服务端最新消息序列号
 * @property totalSeq 服务端最新总序列号（含系统消息）
 * @property lastMsgTime 最新消息时间戳（Unix 秒）
 * @property readSeq 服务端已读游标序列号
 * @property msgMask 群消息屏蔽/接收策略
 * @property allMsgExpired 群历史消息是否全部过期
 * @property noFurtherMsgs 是否无更多可拉取消息
 * @property serviceMaxEventSeq 服务端群事件最大序列号
 * @property needCheckSeqOnOpen 打开会话时是否需要二次校验序列号
 */
@JsExport
data class BotSyncGroupNode internal constructor(
    val groupUin: Long,
    val groupName: String,
    val lastMsgSeq: Long,
    val totalSeq: Long,
    val lastMsgTime: Long,
    val readSeq: Long,
    val msgMask: GroupMsgMask,
    val allMsgExpired: Boolean,
    val noFurtherMsgs: Boolean,
    val serviceMaxEventSeq: Long,
    val needCheckSeqOnOpen: Boolean,
)
