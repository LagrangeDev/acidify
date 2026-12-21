package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.service.qzone.*
import org.ntqqrev.acidify.model.album.*

/**
 * Group album read-only APIs (`QunAlbum.trpc.qzone.*`).
 */
public class GroupAlbumApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    /**
     * Fetches the top-level album and media counters for [groupUin].
     */
    public suspend fun fetchMainPage(groupUin: Long): GroupAlbumMainPage =
        client.callService(FetchGroupAlbumMainPage, FetchGroupAlbumMainPage.Req(groupUin))

    /**
     * Fetches a page of albums in [groupUin].
     * Pass the previous page's `nextAttachInfo` to load the next page.
     */
    public suspend fun fetchAlbums(
        groupUin: Long,
        attachInfo: String? = null,
    ): GroupAlbumPage {
        val page = client.callService(
            FetchGroupAlbumList,
            FetchGroupAlbumList.Req(
                groupUin = groupUin,
                attachInfo = attachInfo,
            ),
        )
        return page.copy(
            nextAttachInfo = page.nextAttachInfo?.takeIf { it != attachInfo },
        )
    }

    /**
     * Fetches metadata for a single album [albumId] in [groupUin].
     */
    public suspend fun fetchAlbumInfo(
        groupUin: Long,
        albumId: String,
    ): GroupAlbum? = client.callService(
        FetchGroupAlbumInfo,
        FetchGroupAlbumInfo.Req(
            groupUin = groupUin,
            albumId = albumId,
        ),
    )

    /**
     * Fetches a page of photos and videos inside [albumId] of [groupUin].
     * Pass `nextAttachInfo` (or `prevAttachInfo`) from the previous page to paginate,
     * or provide [batchId] / [lloc] to jump to a specific upload batch or photo.
     */
    public suspend fun fetchMediaList(
        groupUin: Long,
        albumId: String,
        attachInfo: String? = null,
        batchId: Long = 0L,
        lloc: String? = null,
    ): GroupAlbumMediaPage {
        val page = client.callService(
            FetchGroupAlbumMediaList,
            FetchGroupAlbumMediaList.Req(
                groupUin = groupUin,
                albumId = albumId,
                batchId = batchId,
                lloc = lloc,
                attachInfo = attachInfo,
                downloadStatus = 0,
                needDownloadedMask = false,
            ),
        )
        return page.copy(
            prevAttachInfo = page.prevAttachInfo?.takeIf { it != attachInfo },
            nextAttachInfo = page.nextAttachInfo?.takeIf { it != attachInfo },
        )
    }

    /**
     * Fetches a paginated cross-group album overview for the current account.
     */
    public suspend fun fetchAllGroupAlbums(
        attachInfo: String? = null,
    ): AllGroupAlbumPage {
        val page = client.callService(
            FetchAllGroupAlbumList,
            FetchAllGroupAlbumList.Req(attachInfo = attachInfo),
        )
        return page.copy(
            nextAttachInfo = page.nextAttachInfo?.takeIf { it != attachInfo },
        )
    }

    /**
     * Fetches the current account's group album permission set in [groupUin].
     */
    public suspend fun fetchRights(groupUin: Long): GroupAlbumRights =
        client.callService(FetchGroupAlbumRights, FetchGroupAlbumRights.Req(groupUin))
}
