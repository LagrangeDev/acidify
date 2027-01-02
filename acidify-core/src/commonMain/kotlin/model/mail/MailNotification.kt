package org.ntqqrev.acidify.model.mail

import kotlinx.serialization.Serializable

/**
 * A QQ Mail notification entry received in real time via `0x210_0x172` push
 * or returned in `newmaillist` by `https://wx.mail.qq.com/qs/list_notify?f=json`.
 */
@Serializable
public data class MailNotification(
    public val uin: Long,
    public val id: String,
    public val type: Int,
    public val mailboxId: Int,
    public val senderInfo: String,
    public val senderName: String,
    public val senderEmail: String,
    public val senderTime: Long,
    public val senderZone: Int,
    public val receiverEmail: String,
    public val receiverName: String,
    public val size: Int,
    public val status: Int,
    public val title: String,
    public val brief: String,
    public val readUrl: String,
    public val senderLogo: String,
    public val readUrlByCode: String,
)
