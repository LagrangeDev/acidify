package org.ntqqrev.acidify.bot

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * Configuration for [Bot] runtime behaviors (reconnection, contact preloading, and face catalog refresh).
 */
public data class BotConfig(
    public val reconnect: ReconnectPolicy = ReconnectPolicy(),
    public val preloadContactsOnOnline: Boolean = false,
    public val faceRefreshInterval: Duration? = 1.hours,
    public val autoStartRuntime: Boolean = true,
) {
    public val reconnectPolicy: ReconnectPolicy
        get() = reconnect
}
