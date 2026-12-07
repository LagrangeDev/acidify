package org.ntqqrev.acidify.message

import kotlin.js.JsExport

/**
 * 消息附带的 Inline Keyboard（交互按钮面板）
 * @property botAppId 机器人的 App ID，点击服务端回调按钮时需回传
 * @property rows 按钮行列表
 */
@JsExport
data class BotInlineKeyboard internal constructor(
    val botAppId: Long,
    val rows: List<Row>,
) {
    /**
     * 按钮行
     * @property buttons 该行中的按钮列表
     */
    data class Row internal constructor(
        val buttons: List<Button>,
    )

    /**
     * 单个交互按钮
     * @property id 按钮 ID，点击服务端回调按钮时需回传
     * @property label 按钮展示文案
     * @property visitedLabel 按钮点击后的展示文案
     * @property style 按钮样式：`0` 灰色线框，`1` 蓝色主按钮，`2` Adelie 样式
     * @property action 按钮交互行为
     */
    data class Button internal constructor(
        val id: String,
        val label: String,
        val visitedLabel: String,
        val style: Int,
        val action: Action,
    )

    /**
     * 按钮交互行为
     * @property type 行为类型：`0` 跳转链接，`1` 服务端回调，`2` 指令输入/发送，`3` Scheme 跳转，`5` 按钮扩展，`6` TTS
     * @property data 行为负载（链接 URL、指令文本或回调数据）
     * @property unsupportTips 客户端不支持时的提示文案
     * @property permission 按钮点击权限配置
     * @property isReply 触发指令时是否引用原消息
     * @property enter 触发指令时是否直接发送（否则仅填入输入框）
     * @property anchor 锚点行为标识
     * @property clickLimit 按钮点击次数上限
     * @property modal 点击前二次确认弹窗配置，为 `null` 表示无需弹窗确认
     */
    data class Action internal constructor(
        val type: Int,
        val data: String,
        val unsupportTips: String,
        val permission: Permission,
        val isReply: Boolean,
        val enter: Boolean,
        val anchor: Int,
        val clickLimit: Int,
        val modal: Modal? = null,
    )

    /**
     * 按钮点击权限配置
     * @property type 权限类型：`0` 指定用户，`1` 仅管理员，`2` 所有人，`3` 指定身份组
     * @property specifyRoleIds 允许点击的身份组 ID 列表（频道场景）
     * @property specifyUserIds 允许点击的用户 ID 列表
     */
    data class Permission internal constructor(
        val type: Int,
        val specifyRoleIds: List<String>,
        val specifyUserIds: List<String>,
    )

    /**
     * 点击前二次确认弹窗
     * @property content 弹窗提示文案
     * @property confirmText 确认按钮文案
     * @property cancelText 取消按钮文案
     */
    data class Modal internal constructor(
        val content: String,
        val confirmText: String,
        val cancelText: String,
    )
}
