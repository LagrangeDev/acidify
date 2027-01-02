package org.ntqqrev.acidify.api

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.json.Json
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.exception.WebApiException
import org.ntqqrev.acidify.internal.json.*
import org.ntqqrev.acidify.model.mail.MailNotification
import org.ntqqrev.acidify.model.mail.MailNotifyInfo

/**
 * QQ Mail notification query and mailbox action operations (`https://wx.mail.qq.com/qs/`).
 */
public class MailApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    private val mailJson = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    /**
     * Fetches the current mailbox storage usage, unread folder counts, pending new mail
     * notifications, and server-recommended polling interval (`GET /qs/list_notify?f=json`).
     */
    public suspend fun fetchNotifyInfo(): MailNotifyInfo {
        val response = client.httpClient.get(URL_LIST_NOTIFY) {
            withMailHeaders()
        }
        if (!response.status.isSuccess()) {
            throw WebApiException("Failed to fetch QQ Mail notify info", response.status.value)
        }
        val bodyText = response.bodyAsText()
        val parsed = try {
            mailJson.decodeFromString<QQMailListNotifyResponse>(bodyText)
        } catch (e: Exception) {
            throw WebApiException("Failed to decode QQ Mail list_notify response: ${e.message}", response.status.value)
        }
        if (parsed.head.ret != 0) {
            throw WebApiException(
                "QQ Mail list_notify failed (cgi=${parsed.head.cgi})",
                parsed.head.ret,
            )
        }
        return parsed.body.toMailNotifyInfo()
    }

    /**
     * Moves the specified [mailIds] to the dustbin / trash (`POST /qs/move_to_dustbin?f=json`).
     */
    public suspend fun deleteMails(mailIds: List<String>) {
        if (mailIds.isEmpty()) return
        postMailAction(
            url = URL_MOVE_TO_DUSTBIN,
            actionName = "delete QQ Mail items",
            mailIds = mailIds,
        )
    }

    /**
     * Marks the specified [mailIds] as already notified (`POST /qs/mark_notified?f=json`).
     */
    public suspend fun markNotified(mailIds: List<String>) {
        if (mailIds.isEmpty()) return
        postMailAction(
            url = URL_MARK_NOTIFIED,
            actionName = "mark QQ Mail items notified",
            mailIds = mailIds,
        )
    }

    private suspend fun postMailAction(
        url: String,
        actionName: String,
        mailIds: List<String>,
    ) {
        val payload = mailJson.encodeToString(QQMailActionRequest(mailIds = mailIds))
        val response = client.httpClient.post(url) {
            withMailHeaders()
            setBody(payload)
        }
        if (!response.status.isSuccess()) {
            throw WebApiException("Failed to $actionName", response.status.value)
        }
        val bodyText = response.bodyAsText().trim()
        if (bodyText.isNotEmpty()) {
            val head = runCatching {
                mailJson.decodeFromString<QQMailActionResponse>(bodyText).head
            }.getOrNull()
            if (head != null && head.ret != 0) {
                throw WebApiException(
                    "Failed to $actionName (cgi=${head.cgi})",
                    head.ret,
                )
            }
        }
    }

    private suspend fun HttpRequestBuilder.withMailHeaders() {
        val pskey = client.ticket.getPSKey(MAIL_PSKEY_DOMAIN)
        header(HttpHeaders.Cookie, "p_skey=$pskey;p_uin=o0${client.uin};")
        header(HttpHeaders.Accept, "*/*")
        header(HttpHeaders.ContentType, "application/json")
        header("charset", "UTF-8")
        header(
            HttpHeaders.UserAgent,
            "Mozilla / 5.0(compatible; MSIE 10.0; MacOS) NTQQVer/${client.appInfo.currentVersion}",
        )
    }

    private fun QQMailListNotifyBody.toMailNotifyInfo(): MailNotifyInfo = MailNotifyInfo(
        totalSize = totalSize,
        usedSize = usedSize,
        unreadCount = unread,
        newCount = newCount,
        folderTitle = folderList.title,
        folders = folderList.folders.map { it.toMailFolder() },
        status = status,
        isNewLogin = isNewLogin != 0,
        newMails = newMailList.map { it.toMailNotification() },
        nextSyncIntervalSeconds = nextSyncTimeIntervalSec.coerceAtLeast(MIN_SYNC_INTERVAL_SECONDS),
    )

    private fun QQMailFolderItem.toMailFolder(): MailNotifyInfo.Folder = MailNotifyInfo.Folder(
        name = name,
        unreadCount = unreadCount,
    )

    private fun QQMailNotifyItem.toMailNotification(): MailNotification = MailNotification(
        uin = uin,
        id = id,
        type = type,
        mailboxId = mailboxId,
        senderInfo = senderInfo,
        senderName = senderName,
        senderEmail = senderEmail,
        senderTime = senderTime,
        senderZone = senderZone,
        receiverEmail = receiverEmail,
        receiverName = receiverName,
        size = size,
        status = status,
        title = title,
        brief = brief,
        readUrl = readUrl,
        senderLogo = senderLogo,
        readUrlByCode = readUrlByCode,
    )

    private companion object {
        const val MAIL_PSKEY_DOMAIN = "mail.qq.com"
        const val MIN_SYNC_INTERVAL_SECONDS = 600
        const val URL_LIST_NOTIFY = "https://wx.mail.qq.com/qs/list_notify?f=json"
        const val URL_MOVE_TO_DUSTBIN = "https://wx.mail.qq.com/qs/move_to_dustbin?f=json"
        const val URL_MARK_NOTIFIED = "https://wx.mail.qq.com/qs/mark_notified?f=json"
    }
}
