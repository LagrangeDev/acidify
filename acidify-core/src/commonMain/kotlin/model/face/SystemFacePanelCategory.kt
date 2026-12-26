package org.ntqqrev.acidify.model.face

import kotlinx.serialization.Serializable

/**
 * Panel category in the system face catalog (`EmojiPanelCategory`).
 */
@Serializable
public enum class SystemFacePanelCategory(public val value: Int) {
    /** Non-panel / ad-hoc single-fetched faces. */
    OTHER(0),

    /** Standard QQ yellow-face panel (also carries time-limited/holiday groups). */
    NORMAL(1),

    /** Super face (animated Lottie sticker) panel. */
    SUPER(2),

    /** Red-heart / special emoji panel. */
    RED_HEART(3),

    /** Unrecognized panel category. */
    UNKNOWN(-1),
    ;

    public companion object {
        public fun from(value: Int): SystemFacePanelCategory =
            entries.firstOrNull { it.value == value } ?: UNKNOWN
    }
}
