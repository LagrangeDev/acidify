package org.ntqqrev.acidify.model.message

/**
 * Paginated group essence message list result.
 */
public data class EssenceMessageResult(
    public val messages: List<EssenceMessage>,
    public val isEnd: Boolean,
)
