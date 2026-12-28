package org.ntqqrev.acidify.internal.service.group

import org.ntqqrev.acidify.exception.OidbException
import org.ntqqrev.acidify.internal.proto.oidb.SetGroupMsgMaskReq
import org.ntqqrev.acidify.internal.proto.oidb.SetGroupMsgMaskResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.GroupMsgMask

internal object SetGroupMsgMask : OidbService<SetGroupMsgMask.Req, Unit>(0xa80, 1) {
    class Req(
        val groupUin: Long,
        val msgMask: GroupMsgMask,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray = SetGroupMsgMaskReq(
        groups = listOf(
            SetGroupMsgMaskReq.ReqGroupInfo(
                groupUin = payload.groupUin,
                settings = listOf(
                    SetGroupMsgMaskReq.ReqGroupInfo.MemberInfo(
                        uid = ctx.uid,
                        msgMask = payload.msgMask.value,
                    ),
                ),
                op = 1,
                // What the official clients send: 2 on Windows, 3 on macOS, 1 on every other platform.
                clientType = when (ctx.appInfo.os) {
                    "Windows" -> 2
                    "Mac" -> 3
                    else -> 1
                },
            ),
        ),
    ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray) {
        val failed = payload.pbDecode<SetGroupMsgMaskResp>().groups.firstOrNull { it.result != 0 } ?: return
        throw OidbException(oidbCommand, oidbService, failed.result, failed.message)
    }
}
