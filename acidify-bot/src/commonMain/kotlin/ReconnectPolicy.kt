package org.ntqqrev.acidify.bot

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

public data class ReconnectPolicy(
    public val enabled: Boolean = true,
    public val initialDelay: Duration = 1.seconds,
    public val maxDelay: Duration = 30.seconds,
)
