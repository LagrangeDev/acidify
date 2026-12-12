package org.ntqqrev.acidify.model

/**
 * User who reacted to a group message with a face/emoji.
 */
public data class GroupMessageReactionUser(
    public val uin: Long,
    public val nickname: String,
    public val avatarUrl: String,
)
