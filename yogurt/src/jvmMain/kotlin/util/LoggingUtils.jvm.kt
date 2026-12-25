package org.ntqqrev.yogurt.util

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.AppenderBase
import io.ktor.util.logging.*
import org.ntqqrev.acidify.logging.LogHandler
import org.ntqqrev.acidify.logging.LogLevel
import org.ntqqrev.yogurt.YogurtApp
import org.ntqqrev.yogurt.YogurtApp.t

private const val INTERNAL_LOG_TAG = "Core"

private fun Logger.toAcidifyLogHandler(): LogHandler = LogHandler { level, tag, message, throwable ->
    val encoded = "${shortenTag(tag)}|$message"
    when (level) {
        LogLevel.VERBOSE -> trace(encoded)
        LogLevel.DEBUG -> debug(encoded)
        LogLevel.INFO -> info(encoded)
        LogLevel.WARN -> if (throwable == null) warn(encoded) else warn(encoded, throwable)
        LogLevel.ERROR -> if (throwable == null) error(encoded) else error(encoded, throwable)
    }
}

class YogurtConsoleAppender : AppenderBase<ILoggingEvent>() {
    override fun append(eventObject: ILoggingEvent) {
        val [actualTag, actualMessage] = if (eventObject.loggerName == INTERNAL_LOG_TAG) {
            val splitIndex = eventObject.formattedMessage.indexOf('|')
            if (splitIndex != -1) {
                eventObject.formattedMessage.substring(0, splitIndex) to
                        eventObject.formattedMessage.substring(splitIndex + 1)
            } else {
                eventObject.loggerName to eventObject.formattedMessage
            }
        } else {
            eventObject.loggerName to eventObject.formattedMessage
        }
        formatColoredLog(
            level = when (eventObject.level.toInt()) {
                Level.TRACE_INT -> LogLevel.VERBOSE
                Level.DEBUG_INT -> LogLevel.DEBUG
                Level.INFO_INT -> LogLevel.INFO
                Level.WARN_INT -> LogLevel.WARN
                Level.ERROR_INT -> LogLevel.ERROR
                else -> LogLevel.INFO
            },
            tag = actualTag,
            message = actualMessage,
            stackTrace = eventObject.throwableProxy?.let {
                buildString {
                    append(it.className)
                    append(": ")
                    append(it.message)
                    append('\n')
                    it.stackTraceElementProxyArray.forEach { frame ->
                        append('\t')
                        append(frame)
                        append('\n')
                    }
                }
            },
        ).let(t::println)
    }
}

actual val YogurtApp.logHandler: LogHandler by lazy {
    KtorSimpleLogger(INTERNAL_LOG_TAG).toAcidifyLogHandler()
}
