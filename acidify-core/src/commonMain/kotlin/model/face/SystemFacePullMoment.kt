package org.ntqqrev.acidify.model.face

import kotlinx.serialization.Serializable

/**
 * Trigger reason sent in `OidbSvcTrpcTcp.0x9154_1` (`PullMoment`).
 */
@Serializable
public enum class SystemFacePullMoment(public val value: Int) {
    /** Initial/reinstall pull. */
    REINSTALL(0),

    /** First chat window open after restart. */
    RESTART_FIRST_AIO(1),

    /** Triggered on login. */
    LOGIN_APP(2),

    /** Triggered after a single-face fetch returned `needRefreshPanel = true`. */
    SINGLE_PULL_NOTIFY(3),

    /** Triggered by a specific random-emoji result. */
    TRIGGER_SPECIFIC_EMOJI_RANDOM_RESULT(4),

    /** First guild home page open. */
    GUILD_FIRST_HOME_PAGE(5),

    /** Unrecognized pull moment. */
    UNKNOWN(-1),
    ;

    public companion object {
        public fun from(value: Int): SystemFacePullMoment =
            entries.firstOrNull { it.value == value } ?: UNKNOWN
    }
}
