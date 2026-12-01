package org.ntqqrev.acidify.struct

import kotlin.js.JsExport

/**
 * 群消息屏蔽状态
 */
@JsExport
enum class GroupMsgMask(val value: Int) {
    /**
     * 接收并提醒
     */
    NOTIFY(1),

    /**
     * 收进群助手且不提醒
     */
    ASSISTANT(2),

    /**
     * 屏蔽群消息
     */
    SHIELD(3),

    /**
     * 接收消息但不提醒
     */
    RECEIVE(4);

    companion object {
        fun from(value: Int): GroupMsgMask {
            return entries.firstOrNull { it.value == value } ?: NOTIFY
        }
    }
}