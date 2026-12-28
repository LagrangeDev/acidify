package org.ntqqrev.acidify.internal.service.group

import org.ntqqrev.acidify.internal.proto.oidb.FetchGroupExtraInfoReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchGroupExtraInfoResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.GroupMsgMask
import kotlin.time.Clock

internal object FetchGroupExtraInfo : OidbService<Long, FetchGroupExtraInfo.Resp>(0x88d, 0) {
    class Resp(
        val latestMessageSeq: Long,
        val msgMask: GroupMsgMask,
        val isWholeMuted: Boolean,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Long): ByteArray = FetchGroupExtraInfoReq(
        appId = ctx.appInfo.subAppId,
        config = listOf(
            FetchGroupExtraInfoReq.ReqGroupInfo(
                groupUin = payload,
                flags = FetchGroupExtraInfoReq.ReqGroupInfo.Flags(
                    latestMessageSeq = true,
                    shutUpAllTimestamp = true,
                    msgMask = true,
                ),
            ),
        ),
    ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): Resp {
        val results = payload.pbDecode<FetchGroupExtraInfoResp>().info.firstOrNull()?.results
            ?: FetchGroupExtraInfoResp.RspGroupInfo.GroupInfo()
        val now = Clock.System.now().epochSeconds
        return Resp(
            latestMessageSeq = results.latestMessageSeq,
            msgMask = GroupMsgMask.from(results.msgMask),
            isWholeMuted = results.shutUpAllTimestamp > now,
        )
    }
}
