package org.ntqqrev.acidify.model.message

/**
 * Conversation scene for a message.
 */
public enum class MessageScene {
    /** Private friend chat. */
    FRIEND,

    /** Group chat. */
    GROUP,

    /** Temporary session (e.g., via group). */
    TEMP,
}
