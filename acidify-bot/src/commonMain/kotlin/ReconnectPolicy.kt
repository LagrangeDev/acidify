package org.ntqqrev.acidify.bot

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Automatic reconnection policy for [ReconnectSupervisor].
 */
public data class ReconnectPolicy(
    public val enabled: Boolean = true,
    public val initialDelay: Duration = 1.seconds,
    public val maxDelay: Duration = 30.seconds,
    public val maxAttempts: Int? = null,
) {
    init {
        require(initialDelay > Duration.ZERO) { "initialDelay must be positive" }
        require(maxDelay >= initialDelay) { "maxDelay must be >= initialDelay" }
        require(maxAttempts == null || maxAttempts > 0) { "maxAttempts must be positive when specified" }
    }
}
