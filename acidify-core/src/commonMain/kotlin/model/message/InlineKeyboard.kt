package org.ntqqrev.acidify.model.message

/**
 * Interactive inline keyboard attached to a bot message.
 */
public data class InlineKeyboard(
    public val botAppId: Long,
    public val rows: List<Row>,
) {
    /**
     * A row of inline keyboard buttons.
     */
    public data class Row(
        public val buttons: List<Button>,
    )

    /**
     * An interactive button within an inline keyboard row.
     *
     * @property style Button visual style: `0` gray outline, `1` primary blue, `2` Adelie style.
     */
    public data class Button(
        public val id: String,
        public val label: String,
        public val visitedLabel: String,
        public val style: Int,
        public val action: Action,
    )

    /**
     * Action triggered when clicking an inline keyboard button.
     *
     * @property type Action type: `0` URL link, `1` server callback, `2` command input/send, `3` Scheme, `5` extension, `6` TTS.
     */
    public data class Action(
        public val type: Int,
        public val data: String,
        public val unsupportTips: String,
        public val permission: Permission,
        public val isReply: Boolean,
        public val enter: Boolean,
        public val anchor: Int,
        public val clickLimit: Int,
        public val modal: Modal? = null,
    )

    /**
     * Permission constraints controlling who may click a button.
     *
     * @property type Permission type: `0` specified users, `1` admins only, `2` everyone, `3` specified roles.
     */
    public data class Permission(
        public val type: Int,
        public val specifyRoleIds: List<String>,
        public val specifyUserIds: List<String>,
    )

    /**
     * Confirmation dialog shown before executing a button action.
     */
    public data class Modal(
        public val content: String,
        public val confirmText: String,
        public val cancelText: String,
    )
}
