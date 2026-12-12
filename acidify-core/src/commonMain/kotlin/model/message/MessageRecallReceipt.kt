package org.ntqqrev.acidify.model.message

/**
 * Optional metadata allowing IM hosts to recall messages without an extra history-fetch round trip.
 */
public data class MessageRecallReceipt(
    public val clientSequence: Long,
    public val random: Int,
    public val timestamp: Long,
)
