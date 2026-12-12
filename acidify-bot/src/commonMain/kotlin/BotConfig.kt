package org.ntqqrev.acidify.bot

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

public data class BotConfig(
    public val reconnect: ReconnectPolicy = ReconnectPolicy(),
    public val preloadContactsOnOnline: Boolean = false,
    public val faceRefreshInterval: Duration? = 1.hours,
)
