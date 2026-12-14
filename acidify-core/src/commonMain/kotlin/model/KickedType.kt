package org.ntqqrev.acidify.model

import kotlinx.serialization.Serializable

/**
 * Reason category reported by server-initiated `StatusService.KickNT` pushes.
 */
@Serializable
public enum class KickedType(public val value: Int) {
    /** Kicked because another same-platform / multi-instance client logged in. */
    MULTI_INST(0),

    /** Kicked remotely from a mobile client. */
    MOBILE(1),

    /** Kicked because the account password was changed. */
    PASSWORD_CHANGE(2),

    /** Kicked because the client version is too low. */
    LOW_VERSION(3),

    /** Unrecognized kick category. */
    UNKNOWN(-1),
    ;

    public companion object {
        public fun from(value: Int): KickedType =
            entries.firstOrNull { it.value == value } ?: UNKNOWN
    }
}
