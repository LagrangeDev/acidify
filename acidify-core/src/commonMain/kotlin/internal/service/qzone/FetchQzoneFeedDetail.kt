package org.ntqqrev.acidify.internal.service.qzone

import org.ntqqrev.acidify.internal.proto.qzone.FeedDetailReq
import org.ntqqrev.acidify.internal.proto.qzone.FeedDetailRsp
import org.ntqqrev.acidify.internal.qzone.toModel
import org.ntqqrev.acidify.internal.qzone.transferBytes
import org.ntqqrev.acidify.internal.qzone.unionIdBytes
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.qzone.QzoneFeed
import org.ntqqrev.acidify.model.qzone.QzoneFeedRef

internal object FetchQzoneFeedDetail : QzoneQWebService<FetchQzoneFeedDetail.Req, FetchQzoneFeedDetail.Resp>(
    "QzoneV4Service.trpc.qzone.feeds_reader.FeedsReader.GetFeedDetail",
) {
    class Req(
        val feed: QzoneFeedRef?,
        val clientKey: String?,
        val shareKey: String?,
        val entryUrlSchema: String?,
        val attachInfo: String?,
    )

    class Resp(
        val feed: QzoneFeed?,
        val nextAttachInfo: String?,
    )

    override fun buildQWeb(ctx: ServiceContext, payload: Req): ByteArray = FeedDetailReq(
        feedUnionId = payload.feed?.unionIdBytes(),
        clientKey = payload.clientKey,
        shareKey = payload.shareKey,
        attachInfo = payload.attachInfo,
        entryUrlSchema = payload.entryUrlSchema,
        cellFeedTransfer = payload.feed?.transferBytes(),
    ).pbEncode()

    override fun parseQWeb(ctx: ServiceContext, payload: ByteArray): Resp {
        val rsp = payload.pbDecode<FeedDetailRsp>()
        return Resp(
            feed = rsp.feed?.feed?.toModel(),
            nextAttachInfo = rsp.attachInfo.takeIf { rsp.hasMore && it.isNotEmpty() },
        )
    }
}
