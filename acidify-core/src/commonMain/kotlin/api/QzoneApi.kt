package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.service.qzone.FetchQzoneFeeds
import org.ntqqrev.acidify.model.qzone.QzoneFeedCursor
import org.ntqqrev.acidify.model.qzone.QzoneFeedPage

/** Pass the previous page's nextCursor to continue the same timeline. */
public class QzoneApi internal constructor(private val client: AcidifyClient<*>) {
    public suspend fun fetchFriendFeeds(cursor: QzoneFeedCursor? = null): QzoneFeedPage =
        client.callService(FetchQzoneFeeds.Friends(cursor))

    public suspend fun fetchMainPageFeeds(hostUin: Long, cursor: QzoneFeedCursor? = null): QzoneFeedPage =
        client.callService(FetchQzoneFeeds.MainPage(hostUin, cursor))

    public suspend fun fetchPublicRecomFeeds(cursor: QzoneFeedCursor? = null): QzoneFeedPage =
        client.callService(FetchQzoneFeeds.PublicRecom(client.uin, cursor))
}
