package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.FriendRequest

@JsExport
@JsName("FriendRequest")
public class JsFriendRequest internal constructor(
    public val time: Long,
    public val initiatorUin: Long,
    public val initiatorUid: String,
    public val targetUserUin: Long,
    public val targetUserUid: String,
    public val state: String,
    public val comment: String,
    public val via: String,
    public val isFiltered: Boolean,
)

internal fun FriendRequest.toJs(): JsFriendRequest = JsFriendRequest(
    time = time,
    initiatorUin = initiatorUin,
    initiatorUid = initiatorUid,
    targetUserUin = targetUserUin,
    targetUserUid = targetUserUid,
    state = state.toJs(),
    comment = comment,
    via = via,
    isFiltered = isFiltered,
)
