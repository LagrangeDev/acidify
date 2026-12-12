package org.ntqqrev.acidify.model.message

/**
 * Result returned by the server when clicking an inline keyboard callback button.
 */
public data class InlineKeyboardClickResult(
    public val status: Int,
    public val promptText: String,
    public val promptType: Int,
    public val promptIcon: Int,
)
