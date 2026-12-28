package org.ntqqrev.acidify.internal.service.file

import org.ntqqrev.acidify.internal.proto.oidb.Oidb0x6D9Req
import org.ntqqrev.acidify.internal.service.NoOutputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbEncode
import kotlin.random.Random

internal object BroadcastGroupFile : NoOutputOidbService<BroadcastGroupFile.Req>(0x6d9, 4) {
    class Req(
        val groupUin: Long,
        val fileId: String,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray =
        Oidb0x6D9Req(
            broadcastBody = Oidb0x6D9Req.FeedsReqBody(
                groupUin = payload.groupUin,
                appId = 2,
                info = listOf(
                    Oidb0x6D9Req.FeedsReqBody.FeedsInfo(
                        busiType = 102,
                        fileId = payload.fileId,
                        msgRandom = Random.nextInt(),
                        feedFlag = 1,
                    ),
                ),
            ),
        ).pbEncode()
}
