package org.ntqqrev.acidify.milky.transform

import org.ntqqrev.acidify.bot.event.BotEvent
import org.ntqqrev.acidify.milky.MilkyContext
import org.ntqqrev.milky.Event
import kotlin.time.Clock

internal suspend fun MilkyContext.transformBotEvent(event: BotEvent): Event? {
    return when (event) {
        is BotEvent.Offline -> Event.BotOffline(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.BotOffline.Data(
                reason = event.reason,
            ),
        )

        is BotEvent.MessageReceive -> {
            if (reportSelfMessage || event.message.senderUin != bot.uin) {
                Event.MessageReceive(
                    time = Clock.System.now().epochSeconds,
                    selfId = bot.uin,
                    data = transformIncomingMessage(event.message) ?: return null,
                )
            } else {
                null
            }
        }

        is BotEvent.MessageRecall -> Event.MessageRecall(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.MessageRecall.Data(
                messageScene = event.peer.toMilkyScene(),
                peerId = event.peer.uin,
                messageSeq = event.sequence,
                senderId = event.senderUin,
                operatorId = event.operatorUin,
                displaySuffix = event.displaySuffix,
            ),
        )

        is BotEvent.PinChange -> Event.PeerPinChange(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.PeerPinChange.Data(
                messageScene = event.peer.toMilkyScene(),
                peerId = event.peer.uin,
                isPinned = event.isPinned,
            ),
        )

        is BotEvent.FriendRequest -> Event.FriendRequest(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.FriendRequest.Data(
                initiatorId = event.initiatorUin,
                initiatorUid = event.initiatorUid,
                comment = event.comment,
                via = event.via,
            ),
        )

        is BotEvent.GroupJoinRequest -> Event.GroupJoinRequest(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.GroupJoinRequest.Data(
                groupId = event.groupUin,
                notificationSeq = event.notificationSeq,
                isFiltered = event.isFiltered,
                initiatorId = event.initiatorUin,
                comment = event.comment,
            ),
        )

        is BotEvent.GroupInvitedJoinRequest -> Event.GroupInvitedJoinRequest(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.GroupInvitedJoinRequest.Data(
                groupId = event.groupUin,
                notificationSeq = event.notificationSeq,
                initiatorId = event.invitorUin,
                targetUserId = event.targetUin,
            ),
        )

        is BotEvent.GroupInvitation -> Event.GroupInvitation(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.GroupInvitation.Data(
                groupId = event.groupUin,
                invitationSeq = event.invitationSeq,
                initiatorId = event.initiatorUin,
            ),
        )

        is BotEvent.FriendNudge -> Event.FriendNudge(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.FriendNudge.Data(
                userId = event.userUin,
                isSelfSend = event.isSelfSend,
                isSelfReceive = event.isSelfReceive,
                displayAction = event.displayAction,
                displaySuffix = event.displaySuffix,
                displayActionImgUrl = event.displayActionImgUrl,
            ),
        )

        is BotEvent.FriendDoNotDisturbChange -> Event.FriendDoNotDisturbChange(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.FriendDoNotDisturbChange.Data(
                userId = event.friendUin,
                isDoNotDisturb = event.enabled,
            ),
        )

        is BotEvent.FriendFileUpload -> Event.FriendFileUpload(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.FriendFileUpload.Data(
                userId = if (event.isSelf) event.receiverUin else event.senderUin,
                fileId = event.fileId,
                fileName = event.fileName,
                fileSize = event.fileSize,
                fileHash = event.fileHash.orEmpty(),
                isSelf = event.isSelf,
            ),
        )

        is BotEvent.GroupAdminChange -> Event.GroupAdminChange(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.GroupAdminChange.Data(
                groupId = event.groupUin,
                userId = event.userUin,
                operatorId = bot.getGroup(event.groupUin)?.getOwner()?.uin ?: 0L,
                isSet = event.isSet,
            ),
        )

        is BotEvent.GroupEssenceMessageChange -> Event.GroupEssenceMessageChange(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.GroupEssenceMessageChange.Data(
                groupId = event.groupUin,
                messageSeq = event.sequence,
                operatorId = event.operatorUin,
                isSet = event.isSet,
            ),
        )

        is BotEvent.GroupMemberIncrease -> Event.GroupMemberIncrease(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.GroupMemberIncrease.Data(
                groupId = event.groupUin,
                userId = event.userUin,
                operatorId = event.operatorUin,
                invitorId = event.invitorUin,
            ),
        )

        is BotEvent.GroupMemberDecrease -> Event.GroupMemberDecrease(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.GroupMemberDecrease.Data(
                groupId = event.groupUin,
                userId = event.userUin,
                operatorId = event.operatorUin,
            ),
        )

        is BotEvent.GroupDisband -> Event.GroupDisband(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.GroupDisband.Data(
                groupId = event.groupUin,
                operatorId = event.operatorUin,
            ),
        )

        is BotEvent.GroupNameChange -> Event.GroupNameChange(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.GroupNameChange.Data(
                groupId = event.groupUin,
                newGroupName = event.name,
                operatorId = event.operatorUin,
            ),
        )

        is BotEvent.GroupMsgMaskChange -> event.msgMask?.let { msgMask ->
            Event.GroupMessageReceiveTypeChange(
                time = Clock.System.now().epochSeconds,
                selfId = bot.uin,
                data = Event.GroupMessageReceiveTypeChange.Data(
                    groupId = event.groupUin,
                    messageReceiveType = msgMask.toMilkyString(),
                ),
            )
        }

        is BotEvent.GroupMessageReaction -> Event.GroupMessageReaction(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.GroupMessageReaction.Data(
                groupId = event.groupUin,
                userId = event.userUin,
                messageSeq = event.sequence,
                faceId = event.code,
                reactionType = event.reactionType.toMilkyReactionType(),
                isAdd = event.isAdd,
            ),
        )

        is BotEvent.GroupMute -> Event.GroupMute(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.GroupMute.Data(
                groupId = event.groupUin,
                userId = event.userUin,
                operatorId = event.operatorUin,
                duration = event.durationSeconds,
            ),
        )

        is BotEvent.GroupWholeMute -> Event.GroupWholeMute(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.GroupWholeMute.Data(
                groupId = event.groupUin,
                operatorId = event.operatorUin,
                isMute = event.isMute,
            ),
        )

        is BotEvent.GroupNudge -> Event.GroupNudge(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.GroupNudge.Data(
                groupId = event.groupUin,
                senderId = event.senderUin,
                receiverId = event.receiverUin,
                displayAction = event.displayAction,
                displaySuffix = event.displaySuffix,
                displayActionImgUrl = event.displayActionImgUrl,
            ),
        )

        is BotEvent.GroupFileUpload -> Event.GroupFileUpload(
            time = Clock.System.now().epochSeconds,
            selfId = bot.uin,
            data = Event.GroupFileUpload.Data(
                groupId = event.groupUin,
                userId = event.senderUin,
                fileId = event.fileId,
                fileName = event.fileName,
                fileSize = event.fileSize,
            ),
        )

        else -> null
    }
}
