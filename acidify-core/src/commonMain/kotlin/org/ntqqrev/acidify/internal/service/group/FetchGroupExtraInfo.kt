package org.ntqqrev.acidify.internal.service.group

import org.ntqqrev.acidify.internal.AbstractClient
import org.ntqqrev.acidify.internal.proto.oidb.FetchGroupExtraInfoReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchGroupExtraInfoResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.struct.GroupMsgMask
import kotlin.random.Random

internal object FetchGroupExtraInfo : OidbService<Long, FetchGroupExtraInfo.Resp>(0x88d, 0) {
    class Resp(
        val latestMessageSeq: Long,
        val msgMask: GroupMsgMask,
    )

    override fun buildOidb(client: AbstractClient, payload: Long): ByteArray = FetchGroupExtraInfoReq(
        random = Random.nextInt(),
        config = FetchGroupExtraInfoReq.Config(
            groupUin = payload,
            flags = FetchGroupExtraInfoReq.Config.Flags(
                latestMessageSeq = true,
                msgMask = true,
            )
        )
    ).pbEncode()

    override fun parseOidb(client: AbstractClient, payload: ByteArray): Resp {
        val results = payload.pbDecode<FetchGroupExtraInfoResp>().info.results
        return Resp(
            latestMessageSeq = results.latestMessageSeq,
            msgMask = GroupMsgMask.from(results.msgMask),
        )
    }
}
