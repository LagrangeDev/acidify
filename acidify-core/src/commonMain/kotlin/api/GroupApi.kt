package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.model.GroupInfo
import org.ntqqrev.acidify.model.GroupMemberInfo
import org.ntqqrev.acidify.model.GroupMsgMask

public class GroupApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    public suspend fun fetchGroups(): List<GroupInfo> =
        TODO("FetchGroups")

    public suspend fun fetchMembers(groupUin: Long): List<GroupMemberInfo> =
        TODO("FetchGroupMembers")

    public suspend fun setMsgMask(groupUin: Long, mask: GroupMsgMask): Unit =
        TODO("SetGroupMsgMask")

    public suspend fun setEssenceMessage(
        groupUin: Long,
        sequence: Long,
        isSet: Boolean,
        random: Int? = null,
    ): Unit = TODO("SetGroupEssenceMessage")
}
