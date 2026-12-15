package org.ntqqrev.acidify.internal.service.qzone

import org.ntqqrev.acidify.internal.proto.qzone.RepliesReq
import org.ntqqrev.acidify.internal.proto.qzone.RepliesRsp
import org.ntqqrev.acidify.internal.qzone.toModel
import org.ntqqrev.acidify.internal.qzone.toProto
import org.ntqqrev.acidify.internal.qzone.transferBytes
import org.ntqqrev.acidify.internal.qzone.unionIdBytes
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.qzone.QzoneComment
import org.ntqqrev.acidify.model.qzone.QzoneCommentRef
import org.ntqqrev.acidify.model.qzone.QzoneFeedRef

internal object FetchQzoneReplies : QzoneQWebService<FetchQzoneReplies.Req, FetchQzoneReplies.Resp>(
    "QzoneV4Service.trpc.qzone.feeds_reader.FeedsReader.GetReplies",
) {
    class Req(
        val feed: QzoneFeedRef,
        val comment: QzoneCommentRef,
        val attachInfo: String?,
        val commentAttachInfo: String?,
    )

    class Resp(
        val totalCount: Int,
        val replies: List<QzoneComment>,
        val nextAttachInfo: String?,
    )

    override fun buildQWeb(ctx: ServiceContext, payload: Req): ByteArray = RepliesReq(
        feedUnionId = payload.feed.unionIdBytes(),
        commentAttachInfo = payload.commentAttachInfo,
        comment = payload.comment.toProto(),
        replyAttachInfo = payload.attachInfo,
        cellFeedTransfer = payload.feed.transferBytes(),
    ).pbEncode()

    override fun parseQWeb(ctx: ServiceContext, payload: ByteArray): Resp {
        val rsp = payload.pbDecode<RepliesRsp>()
        val replies = rsp.replies.map { it.toModel() }
        return Resp(
            totalCount = rsp.totalCount.coerceAtLeast(replies.size),
            replies = replies,
            nextAttachInfo = rsp.replyAttachInfo.takeIf { rsp.hasMore && it.isNotEmpty() },
        )
    }
}
