package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.service.qzone.FetchQzoneFeeds
import org.ntqqrev.acidify.model.qzone.QzoneFeedCursor
import org.ntqqrev.acidify.model.qzone.QzoneFeedPage
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** Pass the previous page's nextCursor to continue the same timeline. */
public class QzoneApi internal constructor(private val client: AcidifyClient<*>) {
    public suspend fun fetchFriendFeeds(cursor: QzoneFeedCursor? = null): QzoneFeedPage {
        val refreshId = cursor?.refreshId?.ifEmpty { null } ?: Uuid.random().toString()
        val resp = client.callService(
            FetchQzoneFeeds.Friends,
            FetchQzoneFeeds.Friends.Req(
                attachInfo = cursor?.attachInfo,
                refreshId = refreshId,
            ),
        )
        return QzoneFeedPage(
            feeds = resp.feeds,
            nextCursor = resp.nextAttachInfo
                ?.takeIf { it != cursor?.attachInfo }
                ?.let { QzoneFeedCursor(it, refreshId) },
        )
    }

    public suspend fun fetchMainPageFeeds(hostUin: Long, cursor: QzoneFeedCursor? = null): QzoneFeedPage {
        val resp = client.callService(
            FetchQzoneFeeds.MainPage,
            FetchQzoneFeeds.MainPage.Req(
                hostUin = hostUin,
                attachInfo = cursor?.attachInfo,
            ),
        )
        return QzoneFeedPage(
            feeds = resp.feeds,
            nextCursor = resp.nextAttachInfo
                ?.takeIf { it != cursor?.attachInfo }
                ?.let { QzoneFeedCursor(it) },
        )
    }

    public suspend fun fetchPublicRecomFeeds(cursor: QzoneFeedCursor? = null): QzoneFeedPage {
        val refreshId = cursor?.refreshId?.ifEmpty { null }
            ?: "${client.uin}_${Clock.System.now().toEpochMilliseconds()}"
        val resp = client.callService(
            FetchQzoneFeeds.PublicRecom,
            FetchQzoneFeeds.PublicRecom.Req(
                attachInfo = cursor?.attachInfo,
                refreshId = refreshId,
            ),
        )
        return QzoneFeedPage(
            feeds = resp.feeds,
            nextCursor = resp.nextAttachInfo
                ?.takeIf { it != cursor?.attachInfo }
                ?.let { QzoneFeedCursor(it, refreshId) },
        )
    }
}
