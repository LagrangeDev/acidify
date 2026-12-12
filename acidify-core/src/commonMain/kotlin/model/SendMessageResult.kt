package org.ntqqrev.acidify.model

public data class SendMessageResult(
    public val sequence: Long,
    public val sendTime: Long,
    public val forwardResId: String? = null,
)
