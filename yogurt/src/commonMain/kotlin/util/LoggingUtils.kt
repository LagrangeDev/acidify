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

            is ProtocolEvent.GroupInvitedJoinRequestPush ->
                logger.d { "邀请入群申请推送 group=${event.groupUin}, invitor=${event.invitorUid}, target=${event.targetUid}" }

            is ProtocolEvent.GroupInvitationPush ->
                logger.d { "入群邀请推送 group=${event.groupUin}, invitor=${event.invitorUid}" }

            is ProtocolEvent.FriendFileUploaded ->
                logger.d { "好友文件上传 sender=${event.senderUin}, file=${event.fileName} (${event.fileSize}B)" }

            is ProtocolEvent.GroupFileUploaded ->
                logger.d { "群文件上传 group=${event.groupUin}, sender=${event.senderUin}, file=${event.fileName} (${event.fileSize}B)" }

            is ProtocolEvent.FriendRequestReceived ->
                logger.d { "好友申请 initiator=${event.initiatorUin}, comment=${event.comment}" }

            is ProtocolEvent.FriendNudge ->
                logger.d { "好友戳一戳 user=${event.userUin}, action=${event.displayAction}" }

            is ProtocolEvent.FriendDoNotDisturbChanged ->
                logger.d { "好友免打扰变更 uid=${event.friendUid}, enabled=${event.enabled}" }

            is ProtocolEvent.GroupAdminChanged ->
                logger.d { "群管理员变更 group=${event.groupUin}, uid=${event.userUid}, isSet=${event.isSet}" }

            is ProtocolEvent.GroupEssenceMessageChanged ->
                logger.d { "群精华消息变更 group=${event.groupUin}, seq=${event.sequence}, isSet=${event.isSet}" }

            is ProtocolEvent.GroupMemberIncreased ->
                logger.d { "群成员增加 group=${event.groupUin}, uid=${event.userUid}" }

            is ProtocolEvent.GroupMemberDecreased ->
                logger.d { "群成员减少 group=${event.groupUin}, uid=${event.userUid}" }

            is ProtocolEvent.GroupDisbanded ->
                logger.d { "群解散 group=${event.groupUin}, operator=${event.operatorUid}" }

            is ProtocolEvent.GroupNameChanged ->
                logger.d { "群名变更 group=${event.groupUin}, name=${event.name}" }

            is ProtocolEvent.GroupMuted ->
                logger.d { "群禁言 group=${event.groupUin}, uid=${event.userUid}, duration=${event.durationSeconds}s" }

            is ProtocolEvent.GroupWholeMuted ->
                logger.d { "群全员禁言 group=${event.groupUin}, isMute=${event.isMute}" }

            is ProtocolEvent.GroupNudge ->
                logger.d { "群戳一戳 group=${event.groupUin}, sender=${event.senderUin}, receiver=${event.receiverUin}" }

            is ProtocolEvent.GroupReactionChanged ->
                logger.d { "群消息回应 group=${event.groupUin}, seq=${event.sequence}, code=${event.code}, isAdd=${event.isAdd}" }

            is ProtocolEvent.GroupSpecialTitleGranted ->
                logger.d { "群头衔变更 group=${event.groupUin}, user=${event.userUin}, title=${event.specialTitle}" }
        }
    }
}
