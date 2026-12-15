package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.service.qzone.FetchQzoneFeeds
import org.ntqqrev.acidify.model.qzone.QzoneFeedCursor
import org.ntqqrev.acidify.model.qzone.QzoneFeedPage
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** Pass the previous page's nextCursor to continue the same timeline. */
public class QzoneApi internal constructor(private val client: AcidifyClient<*>) {
    public suspend fun fetchFriendFeeds(cursor: QzoneFeedCursor? = null): QzoneFeedPage {
        val seq = nextQWebSeq()
        val refreshId = cursor?.refreshId ?: Uuid.random().toString()
        val resp = client.callService(
            FetchQzoneFeeds.Friends,
            FetchQzoneFeeds.Friends.Req(
                seq = seq,
                attachInfo = cursor?.attachInfo,
                refreshId = refreshId,
            ),
        )
        return toFeedPage(resp, seq, cursor, refreshId)
    }

    public suspend fun fetchMainPageFeeds(hostUin: Long, cursor: QzoneFeedCursor? = null): QzoneFeedPage {
        val seq = nextQWebSeq()
        val resp = client.callService(
            FetchQzoneFeeds.MainPage,
            FetchQzoneFeeds.MainPage.Req(
                seq = seq,
                hostUin = hostUin,
                attachInfo = cursor?.attachInfo,
            ),
        )
        return toFeedPage(resp, seq, cursor, refreshId = null)
    }

    public suspend fun fetchPublicRecomFeeds(cursor: QzoneFeedCursor? = null): QzoneFeedPage {
        val seq = nextQWebSeq()
        val refreshId = cursor?.refreshId ?: "${client.uin}_${Clock.System.now().toEpochMilliseconds()}"
        val resp = client.callService(
            FetchQzoneFeeds.PublicRecom,
            FetchQzoneFeeds.PublicRecom.Req(
                seq = seq,
                attachInfo = cursor?.attachInfo,
                refreshId = refreshId,
            ),
        )
        return toFeedPage(resp, seq, cursor, refreshId)
    }

    private fun nextQWebSeq(): Long = Random.nextLong(1, Int.MAX_VALUE.toLong())

    private fun toFeedPage(
        resp: FetchQzoneFeeds.Resp,
        expectedSeq: Long,
        cursor: QzoneFeedCursor?,
        refreshId: String?,
    ): QzoneFeedPage {
        check(resp.seq == expectedSeq) { "QWeb sequence mismatch" }
        val nextCursor = if (
            resp.hasMore &&
            resp.attachInfo.isNotEmpty() &&
            resp.attachInfo != cursor?.attachInfo
        ) {
            QzoneFeedCursor(
                attachInfo = resp.attachInfo,
                refreshId = refreshId?.ifEmpty { null },
            )
        } else {
            null
        }
        return QzoneFeedPage(
            feeds = resp.feeds,
            nextCursor = nextCursor,
        )
    }
}
