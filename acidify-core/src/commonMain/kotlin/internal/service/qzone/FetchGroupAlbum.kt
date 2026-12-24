package org.ntqqrev.acidify.internal.service.qzone

import org.ntqqrev.acidify.internal.proto.qzone.*
import org.ntqqrev.acidify.internal.qzone.toModel
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.album.*

internal object FetchGroupAlbumMainPage : QunAlbumQWebService<FetchGroupAlbumMainPage.Req, GroupAlbumMainPage>(
    "QunAlbum.trpc.qzone.webapp_qun_media.QunMedia.GetMainPage",
) {
    class Req(
        val groupUin: Long,
    )

    override fun buildQWeb(ctx: ServiceContext, payload: Req): ByteArray = QunGetMainPageReq(
        qunId = payload.groupUin.toString(),
    ).pbEncode()

    override fun parseQWeb(ctx: ServiceContext, payload: ByteArray): GroupAlbumMainPage {
        val rsp = payload.pbDecode<QunGetMainPageRsp>()
        return GroupAlbumMainPage(
            albumCount = rsp.albumCount,
            mediaCount = rsp.mediaCount,
        )
    }
}

internal object FetchGroupAlbumList : QunAlbumQWebService<FetchGroupAlbumList.Req, GroupAlbumPage>(
    "QunAlbum.trpc.qzone.webapp_qun_media.QunMedia.GetAlbumList",
) {
    class Req(
        val groupUin: Long,
        val attachInfo: String?,
    )

    override fun buildQWeb(ctx: ServiceContext, payload: Req): ByteArray = QunGetAlbumListReq(
        qunId = payload.groupUin.toString(),
        attachInfo = payload.attachInfo.orEmpty(),
    ).pbEncode()

    override fun parseQWeb(ctx: ServiceContext, payload: ByteArray): GroupAlbumPage {
        val rsp = payload.pbDecode<QunGetAlbumListRsp>()
        return GroupAlbumPage(
            albums = rsp.albumList.map { it.toModel() },
            nextAttachInfo = rsp.attachInfo.takeIf { rsp.hasMore != 0L && it.isNotEmpty() },
            rights = rsp.right?.toModel(),
        )
    }
}

internal object FetchGroupAlbumInfo : QunAlbumQWebService<FetchGroupAlbumInfo.Req, GroupAlbum?>(
    "QunAlbum.trpc.qzone.webapp_qun_media.QunMedia.GetAlbumInfo",
) {
    class Req(
        val groupUin: Long,
        val albumId: String,
    )

    override fun buildQWeb(ctx: ServiceContext, payload: Req): ByteArray = QunGetAlbumInfoReq(
        qunId = payload.groupUin.toString(),
        albumId = payload.albumId,
    ).pbEncode()

    override fun parseQWeb(ctx: ServiceContext, payload: ByteArray): GroupAlbum? =
        payload.pbDecode<QunGetAlbumInfoRsp>().albumInfo?.toModel()
}

internal object FetchGroupAlbumMediaList : QunAlbumQWebService<FetchGroupAlbumMediaList.Req, GroupAlbumMediaPage>(
    "QunAlbum.trpc.qzone.webapp_qun_media.QunMedia.GetMediaList",
) {
    class Req(
        val groupUin: Long,
        val albumId: String,
        val batchId: Long,
        val lloc: String?,
        val attachInfo: String?,
        val downloadStatus: Int,
        val needDownloadedMask: Boolean,
    )

    override fun buildQWeb(ctx: ServiceContext, payload: Req): ByteArray = QunGetMediaListReq(
        qunId = payload.groupUin.toString(),
        albumId = payload.albumId,
        batchId = payload.batchId,
        lloc = payload.lloc.orEmpty(),
        attachInfo = payload.attachInfo.orEmpty(),
        downloadStatus = payload.downloadStatus,
        needDownloadedMask = payload.needDownloadedMask,
    ).pbEncode()

    override fun parseQWeb(ctx: ServiceContext, payload: ByteArray): GroupAlbumMediaPage {
        val rsp = payload.pbDecode<QunGetMediaListRsp>()
        return GroupAlbumMediaPage(
            album = rsp.album?.toModel(),
            batches = rsp.batchList.map { it.toModel() },
            medias = rsp.mediaList.map { it.toModel() },
            prevAttachInfo = rsp.prevAttachInfo.takeIf { rsp.prevHasMore != 0L && it.isNotEmpty() },
            nextAttachInfo = rsp.nextAttachInfo.takeIf { rsp.nextHasMore != 0L && it.isNotEmpty() },
            mediaIndex = rsp.mediaIndex,
            rights = rsp.right?.toModel(),
            totalCount = rsp.totalCount,
        )
    }
}

internal object FetchAllGroupAlbumList : QunAlbumQWebService<FetchAllGroupAlbumList.Req, AllGroupAlbumPage>(
    "QunAlbum.trpc.qzone.webapp_qun_media.QunMedia.GetAllAlbumList",
) {
    class Req(
        val attachInfo: String?,
    )

    override fun buildQWeb(ctx: ServiceContext, payload: Req): ByteArray = QunGetAllAlbumListReq(
        attachInfo = payload.attachInfo.orEmpty(),
    ).pbEncode()

    override fun parseQWeb(ctx: ServiceContext, payload: ByteArray): AllGroupAlbumPage {
        val rsp = payload.pbDecode<QunGetAllAlbumListRsp>()
        return AllGroupAlbumPage(
            groups = rsp.qunList.map { it.toModel() },
            nextAttachInfo = rsp.attachInfo.takeIf { rsp.hasMore != 0L && it.isNotEmpty() },
        )
    }
}

internal object FetchGroupAlbumRights : QunAlbumQWebService<FetchGroupAlbumRights.Req, GroupAlbumRights>(
    "QunAlbum.trpc.qzone.webapp_qun_feeds.FeedsReader.GetQunRight",
) {
    class Req(
        val groupUin: Long,
    )

    override fun buildQWeb(ctx: ServiceContext, payload: Req): ByteArray = QunGetRightReq(
        qunId = payload.groupUin.toString(),
    ).pbEncode()

    override fun parseQWeb(ctx: ServiceContext, payload: ByteArray): GroupAlbumRights =
        payload.pbDecode<QunGetRightRsp>().right?.toModel()
            ?: GroupAlbumRights(rights = emptyList(), normalUpload = false)
}
