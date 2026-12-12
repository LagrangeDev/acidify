package org.ntqqrev.acidify.model

/**
 * Friend request entry.
 */
public data class FriendRequest(
    public val time: Long,
    public val initiatorUin: Long,
    public val initiatorUid: String,
    public val targetUserUin: Long,
    public val targetUserUid: String,
    public val state: RequestState,
    public val comment: String,
    public val via: String,
    public val isFiltered: Boolean,
)
