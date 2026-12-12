package org.ntqqrev.acidify.model.message

/**
 * Group essence message entry.
 */
public data class EssenceMessage(
    public val groupUin: Long,
    public val messageSeq: Long,
    public val messageTime: Long,
    public val senderUin: Long,
    public val senderName: String,
    public val operatorUin: Long,
    public val operatorName: String,
    public val operationTime: Long,
    public val segments: List<EssenceSegment>,
)
