package org.ntqqrev.yogurt.util

import com.github.ajalt.mordant.rendering.TextColors.*
import com.github.ajalt.mordant.rendering.TextStyles.bold
import io.ktor.server.application.*
import io.ktor.server.plugins.di.*
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import org.ntqqrev.acidify.bot.Bot
import org.ntqqrev.acidify.event.ProtocolEvent
import org.ntqqrev.acidify.logging.LogHandler
import org.ntqqrev.acidify.logging.LogLevel
import org.ntqqrev.yogurt.YogurtApp
import kotlin.time.Clock
import kotlin.time.Instant

private val timeFormat = LocalDateTime.Format {
    hour()
    char(':')
    minute()
    char(':')
    second()
}

fun shortenTag(tag: String): String {
    val parts = tag.split('.')
    if (parts.size <= 1) return tag
    return parts.dropLast(1).joinToString(".") { it.take(1) } + "." + parts.last()
}

fun formatColoredLog(
    level: LogLevel,
    tag: String,
    message: String,
    stackTrace: String?,
): String = buildString {
    val now: Instant = Clock.System.now()
    val localNow: LocalDateTime = now.toLocalDateTime(TimeZone.currentSystemDefault())
    append(bold(green(timeFormat.format(localNow))))
    append(' ')
    append(
        when (level) {
            LogLevel.VERBOSE -> gray("TRACE")
            LogLevel.DEBUG -> brightBlue("DEBUG")
            LogLevel.INFO -> green(" INFO")
            LogLevel.WARN -> brightYellow(" WARN")
            LogLevel.ERROR -> brightRed("ERROR")
        },
    )
    append(' ')
    append(
        when (level) {
            LogLevel.VERBOSE -> gray
            LogLevel.ERROR -> brightRed
            else -> cyan
        }(shortenTag(tag)),
    )
    append(' ')
    append(
        when (level) {
            LogLevel.VERBOSE -> gray(message)
            LogLevel.ERROR -> brightRed(message)
            else -> message
        },
    )
    if (stackTrace != null) {
        append('\n')
        append(
            when (level) {
                LogLevel.ERROR -> brightRed
                LogLevel.WARN -> brightYellow
                else -> gray
            }(stackTrace),
        )
    }
}

expect val YogurtApp.logHandler: LogHandler

fun Application.configureEventLogging() = launch {
    val bot = dependencies.resolve<Bot<*>>()
    val logger = bot.client.createLogger("EventLog")

    bot.client.events.collect { event ->
        when (event) {
            is ProtocolEvent.Disconnected ->
                logger.e(event.cause) { "连接已断开：${event.reason}" }

            is ProtocolEvent.SessionUpdated ->
                logger.d { "会话凭据已更新 (uin=${event.session.uin})" }

            is ProtocolEvent.MessageReceived ->
                logger.d { "收到消息 peer=${event.message.peer}, seq=${event.message.sequence}" }

            is ProtocolEvent.MessageRecalled ->
                logger.d { "消息撤回 peer=${event.peer}, seq=${event.sequence}" }

            is ProtocolEvent.ReadReceipt ->
                logger.d { "已读回执 peer=${event.peer}, seq=${event.readSequence}" }

            is ProtocolEvent.PinChanged ->
                logger.d { "置顶变更 peer=${event.peer}, pinned=${event.isPinned}" }

            is ProtocolEvent.GroupMsgMaskChanged ->
                logger.d { "群屏蔽位变更 group=${event.groupUin}, mask=${event.msgMask}" }

            is ProtocolEvent.GroupJoinRequestPush ->
                logger.d { "入群申请推送 group=${event.groupUin}, uid=${event.memberUid}" }
        }
    }
}
