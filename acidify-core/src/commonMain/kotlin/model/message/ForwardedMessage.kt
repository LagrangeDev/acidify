package org.ntqqrev.acidify.model.message

/**
 * Single message entry inside a decoded merged forward bundle.
 */
public data class ForwardedMessage(
    public val sequence: Long,
    public val senderName: String,
    public val avatarUrl: String,
    public val timestamp: Long,
    public val segments: List<IncomingSegment>,
)
