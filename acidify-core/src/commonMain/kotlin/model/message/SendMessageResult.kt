package org.ntqqrev.acidify.model.message

/**
 * Receipt metadata returned after sending a message.
 */
public data class SendMessageResult(
    public val sequence: Long,
    public val sendTime: Long,
    public val forwardResId: String? = null,
)
