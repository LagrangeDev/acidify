package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.GroupMemberInfo

@JsExport
@JsName("GroupMemberInfo")
public class JsGroupMemberInfo internal constructor(
    public val uin: Long,
    public val uid: String,
    public val nickname: String,
    public val card: String,
    public val specialTitle: String,
    public val level: Int,
    public val joinedAt: Long,
    public val lastSpokeAt: Long,
    public val mutedUntil: Long?,
    public val role: String,
)

internal fun GroupMemberInfo.toJs(): JsGroupMemberInfo = JsGroupMemberInfo(
    uin = uin,
    uid = uid,
    nickname = nickname,
    card = card,
    specialTitle = specialTitle,
    level = level,
    joinedAt = joinedAt,
    lastSpokeAt = lastSpokeAt,
    mutedUntil = mutedUntil,
    role = role.toJs(),
)
