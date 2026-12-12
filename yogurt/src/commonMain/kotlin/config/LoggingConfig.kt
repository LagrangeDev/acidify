package org.ntqqrev.yogurt.config

import com.github.ajalt.mordant.rendering.AnsiLevel
import kotlinx.serialization.Serializable
import org.ntqqrev.acidify.logging.LogLevel

@Serializable
data class LoggingConfig(
    val ansiLevel: AnsiLevel = AnsiLevel.ANSI256,
    val coreLogLevel: LogLevel = LogLevel.DEBUG,
)
