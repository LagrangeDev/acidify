package org.ntqqrev.acidify.model

/**
 * Approval state for friend and group join requests.
 */
public enum class RequestState(public val value: Int) {
    /** Default / unknown state. */
    DEFAULT(0),

    /** Pending review. */
    PENDING(1),

    /** Accepted. */
    ACCEPTED(2),

    /** Rejected. */
    REJECTED(3),

    /** Ignored. */
    IGNORED(4),

    /** Handled (e.g. already processed or expired). */
    HANDLED(5),
    ;

    public companion object {
        public fun from(value: Int): RequestState =
            entries.firstOrNull { it.value == value } ?: DEFAULT
    }
}
