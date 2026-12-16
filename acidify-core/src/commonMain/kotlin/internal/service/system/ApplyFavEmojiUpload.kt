package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.exception.ServiceInternalException
import org.ntqqrev.acidify.internal.proto.misc.FavEmojiApplyExt
import org.ntqqrev.acidify.internal.proto.misc.FavEmojiUploadApplyReq
import org.ntqqrev.acidify.internal.proto.misc.FavEmojiUploadApplyResp
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode

internal object ApplyFavEmojiUpload :
    Service<ApplyFavEmojiUpload.Req, ApplyFavEmojiUpload.Resp>("ImgStore.BDHExpressionRoam") {

    internal class Req(
        val fileMd5: ByteArray,
        val fileSize: Long,
        val isMarketFace: Boolean = false,
        val packageId: Int = 0,
        val emojiId: String = "0",
    )

    internal class Resp(
        val fileExists: Boolean,
        val upUkey: ByteArray,
        val svrResId: String,
    )

    override fun build(ctx: ServiceContext, payload: Req): ByteArray {
        val ext = FavEmojiApplyExt(
            marketFace = if (payload.isMarketFace) {
                FavEmojiApplyExt.MarketFaceExt(
                    isMarketFace = 1,
                    packageId = payload.packageId,
                    emojiId = payload.emojiId,
                )
            } else {
                FavEmojiApplyExt.MarketFaceExt(
                    isMarketFace = 0,
                    packageId = 0,
                    emojiId = "0",
                )
            },
            flag = 1,
        ).pbEncode()

        return FavEmojiUploadApplyReq(
            netType = 3,
            subCmd = 1,
            tryUpImgReq = listOf(
                FavEmojiUploadApplyReq.TryUpImgReq(
                    groupCode = 0L,
                    srcUin = ctx.uin,
                    fileId = 0L,
                    fileMd5 = payload.fileMd5,
                    fileSize = payload.fileSize,
                    srcTerm = 2,
                    platformType = 8,
                    buType = 1,
                    buildVer = "1.0.0",
                    addressBook = true,
                ),
            ),
            commandId = 9,
            extension = ext,
        ).pbEncode()
    }

    override fun parse(ctx: ServiceContext, payload: ByteArray): Resp {
        val resp = payload.pbDecode<FavEmojiUploadApplyResp>()
        val rsp = resp.tryUpImgRsp.firstOrNull()
            ?: throw ServiceInternalException(this, -1, "Empty TryUpImgRsp in ImgStore.BDHExpressionRoam response")
        if (rsp.result != 0) {
            throw ServiceInternalException(this, rsp.result, rsp.failMsg)
        }
        return Resp(
            fileExists = rsp.fileExists,
            upUkey = rsp.upUkey,
            svrResId = rsp.extInfo.svrResId,
        )
    }
}
