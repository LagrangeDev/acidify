package org.ntqqrev.acidify.milky.api.handler

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.ntqqrev.acidify.milky.api.MilkyApiException
import org.ntqqrev.acidify.milky.api.MilkyApiHandler
import org.ntqqrev.acidify.milky.api.define
import org.ntqqrev.acidify.milky.transform.toEventType
import org.ntqqrev.acidify.milky.transform.toIntReactionType
import org.ntqqrev.acidify.milky.transform.toMilkyEntity
import org.ntqqrev.acidify.milky.transform.transformEssenceMessage
import org.ntqqrev.milky.*

internal val SetGroupName: MilkyApiHandler<SetGroupNameInput, SetGroupNameOutput> =
    ApiEndpoint.SetGroupName.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        group.setName(it.newGroupName)
        SetGroupNameOutput()
    }

internal val SetGroupAvatar: MilkyApiHandler<SetGroupAvatarInput, SetGroupAvatarOutput> =
    ApiEndpoint.SetGroupAvatar.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        group.setAvatar(resolveUri(it.imageUri))
        SetGroupAvatarOutput()
    }

internal val SetGroupMemberCard: MilkyApiHandler<SetGroupMemberCardInput, SetGroupMemberCardOutput> =
    ApiEndpoint.SetGroupMemberCard.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        group.getMember(it.userId)?.setCard(it.card)
            ?: bot.client.groups.setMemberCard(it.groupId, it.userId, it.card)
        SetGroupMemberCardOutput()
    }

internal val SetGroupMemberSpecialTitle: MilkyApiHandler<SetGroupMemberSpecialTitleInput, SetGroupMemberSpecialTitleOutput> =
    ApiEndpoint.SetGroupMemberSpecialTitle.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        group.getMember(it.userId)?.setSpecialTitle(it.specialTitle)
            ?: bot.client.groups.setMemberSpecialTitle(it.groupId, it.userId, it.specialTitle)
        SetGroupMemberSpecialTitleOutput()
    }

internal val SetGroupMemberAdmin: MilkyApiHandler<SetGroupMemberAdminInput, SetGroupMemberAdminOutput> =
    ApiEndpoint.SetGroupMemberAdmin.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        group.getMember(it.userId)?.setAdmin(it.isSet)
            ?: bot.client.groups.setMemberAdmin(it.groupId, it.userId, it.isSet)
        SetGroupMemberAdminOutput()
    }

internal val SetGroupMemberMute: MilkyApiHandler<SetGroupMemberMuteInput, SetGroupMemberMuteOutput> =
    ApiEndpoint.SetGroupMemberMute.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        group.getMember(it.userId)?.mute(it.duration)
            ?: bot.client.groups.setMemberMute(it.groupId, it.userId, it.duration)
        SetGroupMemberMuteOutput()
    }

internal val SetGroupWholeMute: MilkyApiHandler<SetGroupWholeMuteInput, SetGroupWholeMuteOutput> =
    ApiEndpoint.SetGroupWholeMute.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        group.setWholeMute(it.isMute)
        SetGroupWholeMuteOutput()
    }

internal val KickGroupMember: MilkyApiHandler<KickGroupMemberInput, KickGroupMemberOutput> =
    ApiEndpoint.KickGroupMember.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        group.getMember(it.userId)?.kick(it.rejectAddRequest)
            ?: bot.client.groups.kickMember(it.groupId, it.userId, it.rejectAddRequest)
        KickGroupMemberOutput()
    }

internal val GetGroupAnnouncements: MilkyApiHandler<GetGroupAnnouncementsInput, GetGroupAnnouncementsOutput> =
    ApiEndpoint.GetGroupAnnouncements.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        val announcements = group.fetchAnnouncements()
        GetGroupAnnouncementsOutput(
            announcements = announcements.map { announcement ->
                GroupAnnouncementEntity(
                    groupId = announcement.groupUin,
                    announcementId = announcement.announcementId,
                    userId = announcement.senderId,
                    time = announcement.time,
                    content = announcement.content,
                    imageUrl = announcement.imageUrl,
                )
            },
        )
    }

internal val SendGroupAnnouncement: MilkyApiHandler<SendGroupAnnouncementInput, SendGroupAnnouncementOutput> =
    ApiEndpoint.SendGroupAnnouncement.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        val imageData = it.imageUri?.let { uri -> resolveUri(uri).readByteArrayAsync() }
        val imageFormat = imageData?.let { data -> codec.getImageInfo(data).format }
        val _ = if (imageData != null) {
            group.sendAnnouncement(
                content = it.content,
                imageData = imageData,
                imageFormat = imageFormat,
            )
        } else {
            group.sendAnnouncement(
                content = it.content,
            )
        }
        SendGroupAnnouncementOutput()
    }

internal val DeleteGroupAnnouncement: MilkyApiHandler<DeleteGroupAnnouncementInput, DeleteGroupAnnouncementOutput> =
    ApiEndpoint.DeleteGroupAnnouncement.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        group.deleteAnnouncement(it.announcementId)
        DeleteGroupAnnouncementOutput()
    }

internal val GetGroupEssenceMessages: MilkyApiHandler<GetGroupEssenceMessagesInput, GetGroupEssenceMessagesOutput> =
    ApiEndpoint.GetGroupEssenceMessages.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        val essenceMessageResult = group.fetchEssenceMessages(
            pageIndex = it.pageIndex,
            pageSize = it.pageSize,
        )
        GetGroupEssenceMessagesOutput(
            messages = coroutineScope {
                essenceMessageResult.messages.map {
                    async { transformEssenceMessage(it) }
                }.awaitAll()
            },
            isEnd = essenceMessageResult.isEnd,
        )
    }

internal val SetGroupEssenceMessage: MilkyApiHandler<SetGroupEssenceMessageInput, SetGroupEssenceMessageOutput> =
    ApiEndpoint.SetGroupEssenceMessage.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        group.setEssenceMessage(it.messageSeq, it.isSet)
        SetGroupEssenceMessageOutput()
    }

internal val QuitGroup: MilkyApiHandler<QuitGroupInput, QuitGroupOutput> =
    ApiEndpoint.QuitGroup.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        group.quit()
        QuitGroupOutput()
    }

internal val SendGroupMessageReaction: MilkyApiHandler<SendGroupMessageReactionInput, SendGroupMessageReactionOutput> =
    ApiEndpoint.SendGroupMessageReaction.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        group.setReaction(
            sequence = it.messageSeq,
            code = it.reaction,
            type = it.reactionType.toIntReactionType(),
            isAdd = it.isAdd,
        )
        SendGroupMessageReactionOutput()
    }

internal val SendGroupNudge: MilkyApiHandler<SendGroupNudgeInput, SendGroupNudgeOutput> =
    ApiEndpoint.SendGroupNudge.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        group.sendNudge(it.userId)
        SendGroupNudgeOutput()
    }

internal val GetGroupNotifications: MilkyApiHandler<GetGroupNotificationsInput, GetGroupNotificationsOutput> =
    ApiEndpoint.GetGroupNotifications.define {
        val (notifications, nextSeq) = bot.client.groups.fetchNotifications(
            isFiltered = it.isFiltered,
            startSequence = it.startNotificationSeq,
            count = it.limit,
        )
        GetGroupNotificationsOutput(
            notifications = notifications.map { n -> n.toMilkyEntity() },
            nextNotificationSeq = nextSeq,
        )
    }

internal val AcceptGroupRequest: MilkyApiHandler<AcceptGroupRequestInput, AcceptGroupRequestOutput> =
    ApiEndpoint.AcceptGroupRequest.define {
        bot.client.groups.setGroupRequest(
            groupUin = it.groupId,
            sequence = it.notificationSeq,
            eventType = it.notificationType.toEventType(),
            accept = true,
            isFiltered = it.isFiltered,
        )
        AcceptGroupRequestOutput()
    }

internal val RejectGroupRequest: MilkyApiHandler<RejectGroupRequestInput, RejectGroupRequestOutput> =
    ApiEndpoint.RejectGroupRequest.define {
        bot.client.groups.setGroupRequest(
            groupUin = it.groupId,
            sequence = it.notificationSeq,
            eventType = it.notificationType.toEventType(),
            accept = false,
            isFiltered = it.isFiltered,
            reason = it.reason ?: "",
        )
        RejectGroupRequestOutput()
    }

internal val AcceptGroupInvitation: MilkyApiHandler<AcceptGroupInvitationInput, AcceptGroupInvitationOutput> =
    ApiEndpoint.AcceptGroupInvitation.define {
        bot.client.groups.setGroupInvitation(
            groupUin = it.groupId,
            invitationSeq = it.invitationSeq,
            accept = true,
        )
        AcceptGroupInvitationOutput()
    }

internal val RejectGroupInvitation: MilkyApiHandler<RejectGroupInvitationInput, RejectGroupInvitationOutput> =
    ApiEndpoint.RejectGroupInvitation.define {
        bot.client.groups.setGroupInvitation(
            groupUin = it.groupId,
            invitationSeq = it.invitationSeq,
            accept = false,
        )
        RejectGroupInvitationOutput()
    }
