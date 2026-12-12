package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.message.InlineKeyboard
import org.ntqqrev.acidify.model.message.InlineKeyboardClickResult

@JsExport
@JsName("InlineKeyboardModal")
public class JsInlineKeyboardModal internal constructor(
    public val content: String,
    public val confirmText: String,
    public val cancelText: String,
)

@JsExport
@JsName("InlineKeyboardPermission")
public class JsInlineKeyboardPermission internal constructor(
    public val type: Int,
    public val specifyRoleIds: Array<String>,
    public val specifyUserIds: Array<String>,
)

@JsExport
@JsName("InlineKeyboardAction")
public class JsInlineKeyboardAction internal constructor(
    public val type: Int,
    public val data: String,
    public val unsupportTips: String,
    public val permission: JsInlineKeyboardPermission,
    public val isReply: Boolean,
    public val enter: Boolean,
    public val anchor: Int,
    public val clickLimit: Int,
    public val modal: JsInlineKeyboardModal?,
)

@JsExport
@JsName("InlineKeyboardButton")
public class JsInlineKeyboardButton internal constructor(
    public val id: String,
    public val label: String,
    public val visitedLabel: String,
    public val style: Int,
    public val action: JsInlineKeyboardAction,
)

@JsExport
@JsName("InlineKeyboardRow")
public class JsInlineKeyboardRow internal constructor(
    public val buttons: Array<JsInlineKeyboardButton>,
)

@JsExport
@JsName("InlineKeyboard")
public class JsInlineKeyboard internal constructor(
    public val botAppId: Long,
    public val rows: Array<JsInlineKeyboardRow>,
)

@JsExport
@JsName("InlineKeyboardClickResult")
public class JsInlineKeyboardClickResult internal constructor(
    public val status: Int,
    public val promptText: String,
    public val promptType: Int,
    public val promptIcon: Int,
)

internal fun InlineKeyboard.toJs(): JsInlineKeyboard = JsInlineKeyboard(
    botAppId = botAppId,
    rows = rows.map { row ->
        JsInlineKeyboardRow(
            buttons = row.buttons.map { button ->
                JsInlineKeyboardButton(
                    id = button.id,
                    label = button.label,
                    visitedLabel = button.visitedLabel,
                    style = button.style,
                    action = JsInlineKeyboardAction(
                        type = button.action.type,
                        data = button.action.data,
                        unsupportTips = button.action.unsupportTips,
                        permission = JsInlineKeyboardPermission(
                            type = button.action.permission.type,
                            specifyRoleIds = button.action.permission.specifyRoleIds.toTypedArray(),
                            specifyUserIds = button.action.permission.specifyUserIds.toTypedArray(),
                        ),
                        isReply = button.action.isReply,
                        enter = button.action.enter,
                        anchor = button.action.anchor,
                        clickLimit = button.action.clickLimit,
                        modal = button.action.modal?.let {
                            JsInlineKeyboardModal(
                                content = it.content,
                                confirmText = it.confirmText,
                                cancelText = it.cancelText,
                            )
                        },
                    ),
                )
            }.toTypedArray(),
        )
    }.toTypedArray(),
)

internal fun InlineKeyboardClickResult.toJs(): JsInlineKeyboardClickResult = JsInlineKeyboardClickResult(
    status = status,
    promptText = promptText,
    promptType = promptType,
    promptIcon = promptIcon,
)
