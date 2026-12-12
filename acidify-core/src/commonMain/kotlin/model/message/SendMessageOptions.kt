package org.ntqqrev.acidify.model.message

/**
 * Optional overrides and callbacks when sending a message.
 */
public data class SendMessageOptions(
    public val clientSequence: Long? = null,
    public val random: Int? = null,
    public val onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
)
