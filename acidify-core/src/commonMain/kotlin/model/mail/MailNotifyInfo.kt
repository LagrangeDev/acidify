package org.ntqqrev.acidify.model.mail

import kotlinx.serialization.Serializable

/**
 * QQ Mail unread summary and pending notifications returned by
 * `https://wx.mail.qq.com/qs/list_notify?f=json`.
 */
@Serializable
public data class MailNotifyInfo(
    public val totalSize: Long,
    public val usedSize: Long,
    public val unreadCount: Int,
    public val newCount: Int,
    public val folderTitle: String,
    public val folders: List<Folder>,
    public val status: Int,
    public val isNewLogin: Boolean,
    public val newMails: List<MailNotification>,
    public val nextSyncIntervalSeconds: Int,
) {
    /**
     * Unread count entry for a single QQ Mail folder.
     */
    @Serializable
    public data class Folder(
        public val name: String,
        public val unreadCount: Int,
    )
}
