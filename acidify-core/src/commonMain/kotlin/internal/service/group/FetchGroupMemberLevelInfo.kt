package org.ntqqrev.acidify.internal.service.group

import org.ntqqrev.acidify.internal.proto.oidb.FetchGroupMemberLevelInfoReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchGroupMemberLevelInfoResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.GroupMemberLevelInfo

internal object FetchGroupMemberLevelInfo : OidbService<Long, GroupMemberLevelInfo>(0xfe7, 4) {
    override fun buildOidb(ctx: ServiceContext, payload: Long): ByteArray = FetchGroupMemberLevelInfoReq(
        groupUin = payload,
        scene = 3,
        reqType = 0,
        params = FetchGroupMemberLevelInfoReq.Params(
            userShowFlag = 1,
            userShowFlagNew = 1,
            field22 = 1,
            field23 = 1,
            field24 = 1,
            field25 = 1,
            field26 = 1,
        ),
        members = ctx.uid.takeIf { it.isNotEmpty() }
            ?.let { listOf(FetchGroupMemberLevelInfoReq.MemberUid(it)) }
            ?: emptyList(),
    ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): GroupMemberLevelInfo {
        val resp = payload.pbDecode<FetchGroupMemberLevelInfoResp>()
        val selfMember = resp.members.firstOrNull()
        val levelInfo = resp.levelInfo
        val userShowFlag = selfMember?.userShowFlag ?: 0
        val userShowFlagNew = selfMember?.userShowFlagNew ?: 0
        val showTitle = userShowFlag != 0
        val showLevel = userShowFlagNew == 0
        val displayMode = when {
            showLevel && showTitle -> GroupMemberLevelInfo.DisplayMode.LEVEL_AND_TITLE
            showLevel -> GroupMemberLevelInfo.DisplayMode.LEVEL_ONLY
            showTitle -> GroupMemberLevelInfo.DisplayMode.TITLE_ONLY
            else -> GroupMemberLevelInfo.DisplayMode.NONE
        }
        return GroupMemberLevelInfo(
            groupUin = resp.groupUin,
            levelNameSeq = levelInfo?.levelNameSeq ?: 0,
            levelNames = levelInfo?.levelNameNewList?.map {
                GroupMemberLevelInfo.LevelName(level = it.level, name = it.name)
            } ?: emptyList(),
            sysShowFlag = levelInfo?.sysShowFlag ?: 0,
            userShowFlag = userShowFlag,
            userShowFlagNew = userShowFlagNew,
            showTitle = showTitle,
            showLevel = showLevel,
            displayMode = displayMode,
        )
    }
}
