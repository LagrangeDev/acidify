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
import org.ntqqrev.acidify.bot.entity.BotFriend
import org.ntqqrev.acidify.bot.entity.BotGroup
import org.ntqqrev.acidify.bot.entity.BotGroupMember
import org.ntqqrev.acidify.bot.event.BotEvent
import org.ntqqrev.acidify.logging.LogHandler
import org.ntqqrev.acidify.logging.LogLevel
import org.ntqqrev.acidify.model.GroupMsgMask
import org.ntqqrev.acidify.model.Peer
import org.ntqqrev.acidify.model.dataline.DatalineDeviceType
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

private val BotFriend.displayName: String
    get() = remark.ifBlank { nickname }

private val BotGroupMember.displayName: String
    get() = card.ifBlank { nickname }.joinToSingleLine()

private val BotFriend.displayString: String
    get() = yellow("$displayName ($uin)")

private val BotGroup.displayString: String
    get() = brightGreen("$name ($uin)")

private val BotGroupMember.displayString: String
    get() = brightCyan("$displayName ($uin)")

private suspend fun Bot<*>.friendDisplay(uin: Long): String =
    getFriend(uin)?.displayString ?: yellow(uin.toString())

private suspend fun Bot<*>.groupDisplay(groupUin: Long): Pair<BotGroup?, String> {
    val group = getGroup(groupUin)
    return group to (group?.displayString ?: brightGreen(groupUin.toString()))
}

private suspend fun BotGroup?.memberDisplay(uin: Long): String =
    this?.getMember(uin)?.displayString ?: brightCyan(uin.toString())

@Suppress("duplicatedCode")
fun Application.configureEventLogging() = launch {
    val bot = dependencies.resolve<Bot<*>>()
    val logger = bot.client.createLogger("EventLog")

    bot.events.collect { event ->
        when (event) {
            is BotEvent.Offline ->
                logger.e(event.cause) { "Bot 已离线，原因：${event.reason}" }

            is BotEvent.Reconnected ->
                logger.i { "Bot 已重新连接" }

            is BotEvent.SessionUpdated ->
                logger.d { "会话凭据已更新 (uin=${event.session.uin})" }

            is BotEvent.MessageReceive -> {
                val msg = event.message
                val prefix = when (msg.peer) {
                    is Peer.Friend -> "[${bot.friendDisplay(msg.peerUin)}]"
                    is Peer.Group -> {
                        val [group, groupStr] = bot.groupDisplay(msg.peerUin)
                        val memberStr = group?.getMember(msg.senderUin)?.displayString
                            ?: msg.extraInfo?.let {
                                val name = it.groupCard.ifBlank { it.nick }.joinToSingleLine()
                                brightCyan("$name (${msg.senderUin})")
                            }
                            ?: brightCyan(msg.senderUin.toString())
                        "[$groupStr] [$memberStr]"
                    }

                    is Peer.Temp -> "[(${msg.peerUin})]"
                }
                val content = msg.segments.joinToString("")
                    .joinToSingleLine()
                    .shorten(50)
                logger.d { "$prefix $content" }
            }

            is BotEvent.DatalineMessageReceive -> {
                val msg = event.message
                val deviceLabel = when (msg.peerDevice) {
                    DatalineDeviceType.PHONE -> "我的手机"
                    DatalineDeviceType.PAD -> "我的Pad"
                    DatalineDeviceType.PC -> "我的电脑"
                    DatalineDeviceType.UNKNOWN -> "其他设备"
                }
                val content = when {
                    msg.segments.isNotEmpty() -> msg.segments.joinToString("")
                    msg.ftnFiles.isNotEmpty() -> msg.ftnFiles.joinToString(", ") { "[文件 ${it.fileName}]" }
                    msg.nfcFiles.isNotEmpty() -> msg.nfcFiles.joinToString(", ") { "[近场文件 ${it.fileName}]" }
                    else -> "[subCmd=${msg.subCmd}]"
                }.joinToSingleLine().shorten(50)
                logger.d { "[${brightCyan(deviceLabel)}] $content" }
            }

            is BotEvent.MailNotificationReceive -> {
                val mail = event.notification
                val sender = mail.senderName.ifBlank { mail.senderEmail }.joinToSingleLine()
                val title = mail.title.joinToSingleLine().shorten(50)
                logger.d { "[${brightCyan("QQ邮箱")}] $sender: $title" }
            }

            is BotEvent.VoiceTranscribed -> {
                val text = event.text.joinToSingleLine().shorten(50)
                logger.d { "语音转文字完成 (requestId=${event.requestId}, sender=${event.senderUin}, fileId=${event.fileId}): $text" }
            }

            is BotEvent.MessageRecall -> {
                val b = StringBuilder()
                when (val peer = event.peer) {
                    is Peer.Friend -> {
                        b.append("[${bot.friendDisplay(peer.uin)}] ")
                        if (event.senderUin == bot.client.session.uin) {
                            b.append("你撤回了一条消息")
                        } else {
                            b.append("撤回了一条消息")
                        }
                    }

                    is Peer.Group -> {
                        val [group, groupStr] = bot.groupDisplay(peer.uin)
                        val senderStr = group.memberDisplay(event.senderUin)
                        val operatorStr = group.memberDisplay(event.operatorUin)
                        b.append("[$groupStr] [$senderStr] ")
                        if (event.senderUin == event.operatorUin) {
                            b.append("撤回了一条消息")
                        } else {
                            b.append("的消息被 [$operatorStr] 撤回")
                        }
                    }

                    is Peer.Temp -> {
                        b.append("[(${peer.uin})] 撤回了一条消息")
                    }
                }
                if (event.displaySuffix.isNotBlank()) {
                    b.append("，${event.displaySuffix}")
                }
                logger.d { b.toString() }
            }

            is BotEvent.FriendFileUpload -> {
                val peerUin = if (event.isSelf) event.receiverUin else event.senderUin
                val direction = if (event.isSelf) "发送文件" else "收到文件"
                logger.d {
                    "[${bot.friendDisplay(peerUin)}] $direction：${event.fileName} (${event.fileSize}B)"
                }
            }

            is BotEvent.GroupFileUpload -> {
                val [group, groupStr] = bot.groupDisplay(event.groupUin)
                val senderStr = group.memberDisplay(event.senderUin)
                logger.d {
                    "[$groupStr] [$senderStr] 上传文件：${event.fileName} (${event.fileSize}B)"
                }
            }

            is BotEvent.FriendRequest ->
                logger.d { "收到来自 ${event.initiatorUin} 的好友请求，附加信息：${event.comment}" }

            is BotEvent.FriendNudge -> {
                val b = StringBuilder()
                val friendStr = bot.friendDisplay(event.userUin)
                if (event.isSelfSend) {
                    b.append("你")
                    b.append(event.displayAction)
                    if (event.isSelfReceive) {
                        b.append("自己")
                    } else {
                        b.append(friendStr)
                        b.append(' ')
                    }
                    b.append(event.displaySuffix)
                } else {
                    b.append(friendStr)
                    b.append(' ')
                    b.append(event.displayAction)
                    if (event.isSelfReceive) {
                        b.append("你")
                    } else {
                        b.append("自己")
                    }
                    b.append(event.displaySuffix)
                }
                logger.d { b.toString() }
            }

            is BotEvent.FriendDoNotDisturbChange -> {
                val state = if (event.enabled) "开启" else "关闭"
                logger.d { "[${bot.friendDisplay(event.friendUin)}] ${state}了消息免打扰" }
            }

            is BotEvent.FriendSpecialCareChange -> {
                val parts = buildList {
                    event.isSpecialCare?.let { add("特别关心=${if (it) "开启" else "关闭"}") }
                    event.isSpecialCareZone?.let { add("空间特别关心=${if (it) "开启" else "关闭"}") }
                    event.specialCareRingId?.let { add("提示音=${it.ifEmpty { "默认" }}") }
                }
                logger.d { "[${bot.friendDisplay(event.friendUin)}] 特别关心状态变更: ${parts.joinToString(", ")}" }
            }

            is BotEvent.FriendCategoriesChange -> {
                val summary = event.categories?.joinToString(", ") { "${it.name}(#${it.id}, sort=${it.sortId})" }
                logger.d {
                    if (summary != null) {
                        "好友分组变更: [$summary]"
                    } else {
                        "好友分组变更"
                    }
                }
            }

            is BotEvent.FriendDelete -> {
                val display = if (event.friendUin > 0L) {
                    yellow(event.friendUin.toString())
                } else {
                    yellow(event.friendUid)
                }
                logger.d { "好友 [$display] 已被删除" }
            }

            is BotEvent.PinChange -> {
                val state = if (event.isPinned) "置顶" else "取消置顶"
                val peerStr = when (val peer = event.peer) {
                    is Peer.Friend -> bot.friendDisplay(peer.uin)
                    is Peer.Group -> bot.groupDisplay(peer.uin).second
                    is Peer.Temp -> peer.uin.toString()
                }
                logger.d { "[$peerStr] 会话已$state" }
            }

            is BotEvent.GroupAdminChange -> {
                val [group, groupStr] = bot.groupDisplay(event.groupUin)
                val userStr = group.memberDisplay(event.userUin)
                val action = if (event.isSet) "被设置为" else "被取消"
                logger.d { "[$groupStr] [$userStr] ${action}管理员" }
            }

            is BotEvent.GroupEssenceMessageChange -> {
                val [_, groupStr] = bot.groupDisplay(event.groupUin)
                val action = if (event.isSet) "被设置为" else "被取消"
                logger.d { "[$groupStr] 消息 #${event.sequence} ${action}精华消息" }
            }

            is BotEvent.GroupMemberIncrease -> {
                val [group, groupStr] = bot.groupDisplay(event.groupUin)
                val b = StringBuilder("[$groupStr] ${event.userUin} ")
                when {
                    event.operatorUin != null -> {
                        val operatorStr = group.memberDisplay(event.operatorUin!!)
                        b.append("被 [$operatorStr] 同意加入群聊")
                    }

                    event.invitorUin != null -> {
                        val invitorStr = group.memberDisplay(event.invitorUin!!)
                        b.append("被 [$invitorStr] 邀请加入群聊")
                    }

                    else -> b.append("加入了群聊")
                }
                logger.d { b.toString() }
            }

            is BotEvent.GroupMemberDecrease -> {
                val [group, groupStr] = bot.groupDisplay(event.groupUin)
                val b = StringBuilder("[$groupStr] ${event.userUin} ")
                if (event.operatorUin != null && event.operatorUin != event.userUin) {
                    val operatorStr = group.memberDisplay(event.operatorUin!!)
                    b.append("被 [$operatorStr] 移出群聊")
                } else {
                    b.append("退出了群聊")
                }
                logger.d { b.toString() }
            }

            is BotEvent.GroupDisband -> {
                val [_, groupStr] = bot.groupDisplay(event.groupUin)
                logger.d { "[$groupStr] ${event.operatorUin} 解散了群聊" }
            }

            is BotEvent.GroupNameChange -> {
                val [group, groupStr] = bot.groupDisplay(event.groupUin)
                val operatorStr = group.memberDisplay(event.operatorUin)
                logger.d { "[$groupStr] [$operatorStr] 将群名称修改为：${event.name}" }
            }

            is BotEvent.GroupMute -> {
                val [group, groupStr] = bot.groupDisplay(event.groupUin)
                val userStr = group.memberDisplay(event.userUin)
                val operatorStr = group.memberDisplay(event.operatorUin)
                if (event.durationSeconds == 0) {
                    logger.d { "[$groupStr] [$userStr] 被 [$operatorStr] 解除禁言" }
                } else {
                    logger.d { "[$groupStr] [$userStr] 被 [$operatorStr] 禁言 ${event.durationSeconds} 秒" }
                }
            }

            is BotEvent.GroupWholeMute -> {
                val [group, groupStr] = bot.groupDisplay(event.groupUin)
                val operatorStr = group.memberDisplay(event.operatorUin)
                val action = if (event.isMute) "开启了全员禁言" else "关闭了全员禁言"
                logger.d { "[$groupStr] [$operatorStr] $action" }
            }

            is BotEvent.GroupNudge -> {
                val [group, groupStr] = bot.groupDisplay(event.groupUin)
                val selfUin = bot.client.session.uin
                val senderStr = group.memberDisplay(event.senderUin)
                val receiverStr = group.memberDisplay(event.receiverUin)
                val b = StringBuilder("[$groupStr] ")
                if (event.senderUin == selfUin) {
                    b.append("你")
                } else {
                    b.append(senderStr)
                    b.append(' ')
                }
                b.append(event.displayAction)
                if (event.receiverUin == selfUin) {
                    b.append(if (event.senderUin == selfUin) "自己" else "你")
                } else {
                    b.append(receiverStr)
                    b.append(' ')
                }
                b.append(event.displaySuffix)
                logger.d { b.toString() }
            }

            is BotEvent.GroupMessageReaction -> {
                val [group, groupStr] = bot.groupDisplay(event.groupUin)
                val userStr = group.memberDisplay(event.userUin)
                val b = StringBuilder("[$groupStr] [$userStr] ")
                if (event.isAdd) {
                    b.append("对消息 #${event.sequence} 添加了表情回应")
                } else {
                    b.append("取消了对消息 #${event.sequence} 的表情回应")
                }
                b.append(' ')
                bot.faceCatalog.getFaceDetail(event.code)?.let { detail ->
                    b.append(detail.qDes)
                    b.append(' ')
                }
                b.append("(#${event.code}, type=${event.reactionType})")
                logger.d { b.toString() }
            }

            is BotEvent.GroupSpecialTitleGrant -> {
                val [group, groupStr] = bot.groupDisplay(event.groupUin)
                val userStr = group.memberDisplay(event.userUin)
                logger.d { "[$groupStr] 恭喜 $userStr 获得专属头衔 ${event.specialTitle}" }
            }

            is BotEvent.GroupMsgMaskChange -> {
                val [_, groupStr] = bot.groupDisplay(event.groupUin)
                val maskText = when (event.msgMask) {
                    GroupMsgMask.RECEIVE_AND_NOTIFY -> "接收并提醒"
                    GroupMsgMask.RECEIVE_FOLDED -> "收进群助手且不提醒"
                    GroupMsgMask.BLOCK -> "屏蔽群消息"
                    GroupMsgMask.RECEIVE_SILENT -> "接收消息但不提醒"
                    null -> "未知"
                }
                logger.d { "[$groupStr] 群消息屏蔽状态变更为：$maskText" }
            }

            is BotEvent.GroupJoinRequest -> {
                val [_, groupStr] = bot.groupDisplay(event.groupUin)
                logger.d { "[$groupStr] 收到 ${event.initiatorUin} 的入群申请，附加信息：${event.comment}" }
            }

            is BotEvent.GroupInvitedJoinRequest -> {
                val [group, groupStr] = bot.groupDisplay(event.groupUin)
                val invitorStr = group.memberDisplay(event.invitorUin)
                logger.d { "[$groupStr] [$invitorStr] 邀请 ${event.targetUin} 加入群聊" }
            }

            is BotEvent.GroupInvitation ->
                logger.d { "${event.initiatorUin} 邀请自己加入群 ${event.groupUin}" }

            is BotEvent.FriendMessageRead -> {}

            is BotEvent.GroupMessageRead -> {}
        }
    }
}

fun String.joinToSingleLine(): String {
    val b = StringBuilder()
    for (c in this) {
        if (c == '\n' || c == '\r') {
            b.append(' ')
        } else {
            b.append(c)
        }
    }
    return b.toString()
}

fun String.shorten(maxLength: Int, ellipsis: String = "..."): String {
    if (this.length <= maxLength) return this
    if (maxLength <= ellipsis.length) return this.take(maxLength)
    return this.take(maxLength - ellipsis.length) + ellipsis
}
