package org.ntqqrev.acidify.model

/**
 * Pinned friend and group chats for the current account.
 */
public data class PinnedChats(
    public val friendUins: List<Long>,
    public val groupUins: List<Long>,
)
