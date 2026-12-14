package org.ntqqrev.acidify.internal.service.group

import org.ntqqrev.acidify.internal.proto.oidb.FetchGroupMembersReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchGroupMembersResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.GroupMemberInfo
import org.ntqqrev.acidify.model.GroupMemberRole

internal object FetchGroupMembers : OidbService<FetchGroupMembers.Req, FetchGroupMembers.Resp>(0xfe7, 3) {
    class Req(
        val groupUin: Long,
        val cookie: ByteArray? = null,
    )

    class Resp(
        val cookie: ByteArray?,
        val memberDataList: List<GroupMemberInfo>,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray = FetchGroupMembersReq(
        groupUin = payload.groupUin,
        field2 = 5,
        field3 = 2,
        body = FetchGroupMembersReq.Body(
            memberName = true,
            memberCard = true,
            level = true,
            specialTitle = true,
            joinTimestamp = true,
            lastMsgTimestamp = true,
            shutUpTimestamp = true,
            permission = true,
            specialConcerned = true,
        ),
        cookie = payload.cookie,
    ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): Resp {
        val resp = payload.pbDecode<FetchGroupMembersResp>()
        return Resp(
            cookie = resp.cookie,
            memberDataList = resp.members.map {
                val identity = it.id
                GroupMemberInfo(
                    uin = identity.uin,
                    uid = identity.uid,
                    nickname = it.memberName,
                    card = it.memberCard.memberCard ?: "",
                    specialTitle = it.specialTitle ?: "",
                    level = it.level.level,
                    joinedAt = it.joinTimestamp,
                    lastSpokeAt = it.lastMsgTimestamp,
                    mutedUntil = it.shutUpTimestamp,
                    role = GroupMemberRole.from(it.permission),
                    isSpecialConcerned = it.specialConcerned != 0,
                )
            },
        )
    }
}
