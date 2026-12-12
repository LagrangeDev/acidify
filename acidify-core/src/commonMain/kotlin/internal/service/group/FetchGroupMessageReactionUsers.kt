package org.ntqqrev.acidify.internal.service.group

import org.ntqqrev.acidify.internal.proto.oidb.FetchGroupMessageReactionUsersReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchGroupMessageReactionUsersResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.GroupMessageReactionUser

internal object FetchGroupMessageReactionUsers :
    OidbService<FetchGroupMessageReactionUsers.Req, FetchGroupMessageReactionUsers.Resp>(0x9083, 1) {
    class Req(
        val groupUin: Long,
        val sequence: Long,
        val code: String,
        val type: Int,
        val count: Int = 50,
        val cookie: String? = null,
    )

    class Resp(
        val users: List<GroupMessageReactionUser>,
        val cookie: String?,
        val isEnd: Boolean,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray =
        FetchGroupMessageReactionUsersReq(
            groupCode = payload.groupUin,
            sequence = payload.sequence,
            type = payload.type,
            code = payload.code,
            cookie = payload.cookie?.takeIf { it.isNotEmpty() },
            count = payload.count,
        ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): Resp {
        val resp = payload.pbDecode<FetchGroupMessageReactionUsersResp>()
        val users = resp.users
            .filter { it.uin > 0L }
            .map { user ->
                GroupMessageReactionUser(
                    uin = user.uin,
                    nickname = user.nick,
                    avatarUrl = user.headUrl,
                )
            }
        val nextCookie = resp.cookie.takeIf { it.isNotEmpty() }
        return Resp(
            users = users,
            cookie = nextCookie,
            isEnd = resp.isLast ?: (nextCookie == null),
        )
    }
}
