package org.ntqqrev.acidify.model

public data class IncomingMessage(
    public val peer: Peer,
    public val sequence: Long,
    public val timestamp: Long,
    public val senderUin: Long,
    public val senderUid: String,
    public val clientSequence: Long,
    public val random: Int,
    public val messageUid: Long,
    public val segments: List<IncomingSegment>,
)
