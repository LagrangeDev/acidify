package org.ntqqrev.acidify.model

/**
 * Group message notification mask policy.
 */
public enum class GroupMsgMask(public val value: Int) {
    /** Receive messages with notifications. */
    RECEIVE_AND_NOTIFY(1),

    /** Receive messages without notifications. */
    RECEIVE_SILENT(4),

    /** Block group messages. */
    BLOCK(3),

    /** Fold into group assistant without notifications. */
    RECEIVE_FOLDED(2),
    ;

    public companion object {
        public fun from(value: Int): GroupMsgMask =
            entries.firstOrNull { it.value == value } ?: RECEIVE_AND_NOTIFY
    }
}
