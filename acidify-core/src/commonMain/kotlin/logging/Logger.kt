package org.ntqqrev.acidify.logging

public class Logger(
    public val tag: String,
    public val minLevel: LogLevel,
    private val handler: LogHandler,
) {
    public inline fun log(level: LogLevel, throwable: Throwable? = null, message: () -> String) {
        if (level.ordinal >= minLevel.ordinal) {
            dispatch(level, throwable, message())
        }
    }

    @PublishedApi
    internal fun dispatch(level: LogLevel, throwable: Throwable?, message: String) {
        handler.handleLog(level, tag, message, throwable)
    }

    public inline fun v(throwable: Throwable? = null, message: () -> String): Unit =
        log(LogLevel.VERBOSE, throwable, message)

    public inline fun d(throwable: Throwable? = null, message: () -> String): Unit =
        log(LogLevel.DEBUG, throwable, message)

    public inline fun i(throwable: Throwable? = null, message: () -> String): Unit =
        log(LogLevel.INFO, throwable, message)

    public inline fun w(throwable: Throwable? = null, message: () -> String): Unit =
        log(LogLevel.WARN, throwable, message)

    public inline fun e(throwable: Throwable? = null, message: () -> String): Unit =
        log(LogLevel.ERROR, throwable, message)
}
