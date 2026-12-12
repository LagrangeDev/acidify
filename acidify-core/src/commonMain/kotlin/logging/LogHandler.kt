package org.ntqqrev.acidify.logging

public fun interface LogHandler {
    public fun handleLog(
        level: LogLevel,
        tag: String,
        message: String,
        throwable: Throwable?,
    )

    public companion object {
        public val Noop: LogHandler = LogHandler { _, _, _, _ -> }
    }
}
