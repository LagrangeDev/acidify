package org.ntqqrev.acidify.internal.service.qzone

import org.ntqqrev.acidify.internal.proto.qzone.CommentReq
import org.ntqqrev.acidify.internal.proto.qzone.CommentRsp
import org.ntqqrev.acidify.internal.qzone.toModel
import org.ntqqrev.acidify.internal.qzone.transferBytes
import org.ntqqrev.acidify.internal.qzone.unionIdBytes
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.qzone.QzoneComment
import org.ntqqrev.acidify.model.qzone.QzoneFeedRef

internal object FetchQzoneComments : QzoneQWebService<FetchQzoneComments.Req, FetchQzoneComments.Resp>(
    "QzoneV4Service.trpc.qzone.feeds_reader.FeedsReader.GetComment",
) {
    class Req(
        val feed: QzoneFeedRef,
        val attachInfo: String?,
    )

    class Resp(
        val totalCount: Int,
        val comments: List<QzoneComment>,
        val nextAttachInfo: String?,
    )

    override fun buildQWeb(ctx: ServiceContext, payload: Req): ByteArray = CommentReq(
        feedUnionId = payload.feed.unionIdBytes(),
        attachInfo = payload.attachInfo,
        cellFeedTransfer = payload.feed.transferBytes(),
    ).pbEncode()

    override fun parseQWeb(ctx: ServiceContext, payload: ByteArray): Resp {
        val rsp = payload.pbDecode<CommentRsp>()
        val block = rsp.comments
        val comments = block?.comments.orEmpty().map { it.toModel() }
        return Resp(
            totalCount = block?.count ?: comments.size,
            comments = comments,
            nextAttachInfo = rsp.attachInfo.takeIf { rsp.hasMore && it.isNotEmpty() },
        )
    }
}
