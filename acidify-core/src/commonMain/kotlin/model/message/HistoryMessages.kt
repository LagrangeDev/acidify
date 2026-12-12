package org.ntqqrev.acidify.model.message

/**
 * Paginated history message fetch result.
 */
public data class HistoryMessages(
    public val messages: List<IncomingMessage>,
    public val nextStartSequence: Long? = null,
)
