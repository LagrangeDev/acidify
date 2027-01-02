package org.ntqqrev.acidify.internal.json

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal class QQMailResponseHead(
    @SerialName("ret") val ret: Int = 0,
    @SerialName("cgi") val cgi: String = "",
)

@Serializable
internal class QQMailListNotifyResponse(
    @SerialName("head") val head: QQMailResponseHead = QQMailResponseHead(),
    @SerialName("body") val body: QQMailListNotifyBody = QQMailListNotifyBody(),
)

@Serializable
internal class QQMailListNotifyBody(
    @SerialName("total_size") val totalSize: Long = 0L,
    @SerialName("used_size") val usedSize: Long = 0L,
    @SerialName("unread") val unread: Int = 0,
    @SerialName("new") val newCount: Int = 0,
    @SerialName("folderlist") val folderList: QQMailFolderList = QQMailFolderList(),
    @SerialName("status") val status: Int = 0,
    @SerialName("is_new_login") val isNewLogin: Int = 0,
    @SerialName("newmaillist") val newMailList: List<QQMailNotifyItem> = emptyList(),
    @SerialName("next_sync_time_interval_sec") val nextSyncTimeIntervalSec: Int = 0,
)

@Serializable
internal class QQMailFolderList(
    @SerialName("title") val title: String = "",
    @SerialName("f") val folders: List<QQMailFolderItem> = emptyList(),
)

@Serializable
internal class QQMailFolderItem(
    @SerialName("n") val name: String = "",
    @SerialName("nc") val unreadCount: Int = 0,
)

@Serializable
internal class QQMailNotifyItem(
    @SerialName("uin") val uin: Long = 0L,
    @SerialName("id") val id: String = "",
    @SerialName("type") val type: Int = 0,
    @SerialName("mailboxid") val mailboxId: Int = 0,
    @SerialName("senderinfo") val senderInfo: String = "",
    @SerialName("sendername") val senderName: String = "",
    @SerialName("senderemail") val senderEmail: String = "",
    @SerialName("sendertime") val senderTime: Long = 0L,
    @SerialName("senderzone") val senderZone: Int = 0,
    @SerialName("recveremail") val receiverEmail: String = "",
    @SerialName("size") val size: Int = 0,
    @SerialName("status") val status: Int = 0,
    @SerialName("title") val title: String = "",
    @SerialName("brief") val brief: String = "",
    @SerialName("recvername") val receiverName: String = "",
    @SerialName("sender_logo") val senderLogo: String = "",
    @SerialName("readurl") val readUrl: String = "",
    @SerialName("readurlbycode") val readUrlByCode: String = "",
)

@Serializable
internal class QQMailActionRequest(
    @SerialName("mailid") val mailIds: List<String>,
)

@Serializable
internal class QQMailActionResponse(
    @SerialName("head") val head: QQMailResponseHead? = null,
)
