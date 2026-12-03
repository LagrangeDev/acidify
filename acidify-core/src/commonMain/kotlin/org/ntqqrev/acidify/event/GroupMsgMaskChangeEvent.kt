package org.ntqqrev.acidify.event

import org.ntqqrev.acidify.struct.GroupMsgMask
import kotlin.js.JsExport

/**
 * 群消息屏蔽状态变更事件
 * @property groupUin 群号
 * @property msgMask 新的群消息屏蔽设置
 */
@JsExport
data class GroupMsgMaskChangeEvent internal constructor(
    val groupUin: Long,
    val msgMask: GroupMsgMask,
) : AcidifyEvent