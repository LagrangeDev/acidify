package org.ntqqrev.acidify.model.face

import kotlinx.serialization.Serializable

/**
 * Category of a system face group (`SysEmojiGroupType`).
 */
@Serializable
public enum class SystemFaceGroupType(public val value: Int) {
    /** Standard system face group. */
    UNSPECIFIED(0),

    /** Time-limited / holiday-limited emoji group. */
    LIMITED_EMOJI(1),

    /** Unrecognized group type. */
    UNKNOWN(-1),
    ;

    public companion object {
        public fun from(value: Int): SystemFaceGroupType =
            entries.firstOrNull { it.value == value } ?: UNKNOWN
    }
}
