package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.service.qzone.FetchQzoneComments
import org.ntqqrev.acidify.internal.service.qzone.FetchQzoneFeedDetail
import org.ntqqrev.acidify.internal.service.qzone.FetchQzoneFeeds
import org.ntqqrev.acidify.internal.service.qzone.FetchQzoneReplies
import org.ntqqrev.acidify.model.qzone.*
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** Pass the previous page's nextCursor to continue the same timeline. */
public class QzoneApi internal constructor(private val client: AcidifyClient<*>) {
    public suspend fun fetchFriendFeeds(cursor: QzoneFeedPage.Cursor? = null): QzoneFeedPage {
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
                ?.let { QzoneFeedPage.Cursor(it, refreshId) },
        )
    }

    public suspend fun fetchMainPageFeeds(hostUin: Long, cursor: QzoneFeedPage.Cursor? = null): QzoneFeedPage {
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
                ?.let { QzoneFeedPage.Cursor(it) },
        )
    }

    public suspend fun fetchPublicRecomFeeds(cursor: QzoneFeedPage.Cursor? = null): QzoneFeedPage {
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
                ?.let { QzoneFeedPage.Cursor(it, refreshId) },
        )
    }

    public suspend fun fetchFeedDetail(
        feed: QzoneFeed.Ref? = null,
        clientKey: String? = null,
        shareKey: String? = null,
        entryUrlSchema: String? = null,
        attachInfo: String? = null,
    ): QzoneFeedDetail {
        val resp = client.callService(
            FetchQzoneFeedDetail,
            FetchQzoneFeedDetail.Req(
                feed = feed,
                clientKey = clientKey,
                shareKey = shareKey,
                entryUrlSchema = entryUrlSchema,
                attachInfo = attachInfo,
            ),
        )
        return QzoneFeedDetail(
            feed = resp.feed,
            nextAttachInfo = resp.nextAttachInfo?.takeIf { it != attachInfo },
        )
    }

    public suspend fun fetchComments(
        feed: QzoneFeed.Ref,
        attachInfo: String? = null,
    ): QzoneCommentPage {
        val resp = client.callService(
            FetchQzoneComments,
            FetchQzoneComments.Req(
                feed = feed,
                attachInfo = attachInfo,
            ),
        )
        return QzoneCommentPage(
            totalCount = resp.totalCount,
            comments = resp.comments,
            nextAttachInfo = resp.nextAttachInfo?.takeIf { it != attachInfo },
        )
    }

    public suspend fun fetchReplies(
        feed: QzoneFeed.Ref,
        comment: QzoneComment.Ref,
        attachInfo: String? = null,
        commentAttachInfo: String? = null,
    ): QzoneReplyPage {
        val resp = client.callService(
            FetchQzoneReplies,
            FetchQzoneReplies.Req(
                feed = feed,
                comment = comment,
                attachInfo = attachInfo,
                commentAttachInfo = commentAttachInfo,
            ),
        )
        return QzoneReplyPage(
            totalCount = resp.totalCount,
            replies = resp.replies,
            nextAttachInfo = resp.nextAttachInfo?.takeIf { it != attachInfo },
        )
    }
}
