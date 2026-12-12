package org.ntqqrev.acidify.js.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.js.model.JsEssenceMessageResult
import org.ntqqrev.acidify.js.model.JsGroupAnnouncement
import org.ntqqrev.acidify.js.model.JsGroupInfo
import org.ntqqrev.acidify.js.model.JsGroupMemberInfo
import org.ntqqrev.acidify.js.model.JsGroupMessageReactionUser
import org.ntqqrev.acidify.js.model.JsGroupNotificationsPage
import org.ntqqrev.acidify.js.model.toGroupMsgMask
import org.ntqqrev.acidify.js.model.toImageFormat
import org.ntqqrev.acidify.js.model.toJs
import org.ntqqrev.acidify.js.spi.JsMediaSource
import org.ntqqrev.acidify.js.spi.asKotlin
import kotlin.js.Promise

@JsExport
@JsName("GroupApi")
public class JsGroupApi internal constructor(
    private val client: AcidifyClient<*>,
    private val scope: CoroutineScope,
) {
    public fun fetchGroups(): Promise<Array<JsGroupInfo>> = scope.promise {
        client.groups.fetchGroups().map { it.toJs() }.toTypedArray()
    }

    public fun fetchMembers(groupUin: Long): Promise<Array<JsGroupMemberInfo>> = scope.promise {
        client.groups.fetchMembers(groupUin).map { it.toJs() }.toTypedArray()
    }

    public fun setName(groupUin: Long, name: String): Promise<Unit> = scope.promise {
        client.groups.setName(groupUin, name)
    }

    public fun setAvatar(groupUin: Long, source: JsMediaSource): Promise<Unit> = scope.promise {
        client.groups.setAvatar(groupUin, source.asKotlin())
    }

    public fun setMemberCard(groupUin: Long, memberUin: Long, card: String): Promise<Unit> = scope.promise {
        client.groups.setMemberCard(groupUin, memberUin, card)
    }

    public fun setMemberSpecialTitle(
        groupUin: Long,
        memberUin: Long,
        specialTitle: String,
    ): Promise<Unit> = scope.promise {
        client.groups.setMemberSpecialTitle(groupUin, memberUin, specialTitle)
    }

    public fun setMemberAdmin(groupUin: Long, memberUin: Long, isAdmin: Boolean): Promise<Unit> = scope.promise {
        client.groups.setMemberAdmin(groupUin, memberUin, isAdmin)
    }

    public fun setMemberMute(
        groupUin: Long,
        memberUin: Long,
        durationSeconds: Int,
    ): Promise<Unit> = scope.promise {
        client.groups.setMemberMute(groupUin, memberUin, durationSeconds)
    }

    public fun setWholeMute(groupUin: Long, isMute: Boolean): Promise<Unit> = scope.promise {
        client.groups.setWholeMute(groupUin, isMute)
    }

    public fun kickMember(
        groupUin: Long,
        memberUin: Long,
        rejectAddRequest: Boolean = false,
        reason: String = "",
    ): Promise<Unit> = scope.promise {
        client.groups.kickMember(groupUin, memberUin, rejectAddRequest, reason)
    }

    public fun quit(groupUin: Long): Promise<Unit> = scope.promise {
        client.groups.quit(groupUin)
    }

    public fun setMsgMask(groupUin: Long, mask: String): Promise<Unit> = scope.promise {
        client.groups.setMsgMask(groupUin, mask.toGroupMsgMask())
    }

    public fun sendNudge(groupUin: Long, targetUin: Long): Promise<Unit> = scope.promise {
        client.groups.sendNudge(groupUin, targetUin)
    }

    public fun setReaction(
        groupUin: Long,
        sequence: Long,
        code: String,
        type: Int = 1,
        isAdd: Boolean = true,
    ): Promise<Unit> = scope.promise {
        client.groups.setReaction(groupUin, sequence, code, type, isAdd)
    }

    public fun fetchReactionUsers(
        groupUin: Long,
        sequence: Long,
        code: String,
        type: Int = 1,
        count: Int = 50,
    ): Promise<Array<JsGroupMessageReactionUser>> = scope.promise {
        client.groups.fetchReactionUsers(groupUin, sequence, code, type, count)
            .map { it.toJs() }
            .toTypedArray()
    }

    public fun setEssenceMessage(
        groupUin: Long,
        sequence: Long,
        isSet: Boolean,
        random: Int? = null,
    ): Promise<Unit> = scope.promise {
        client.groups.setEssenceMessage(groupUin, sequence, isSet, random)
    }

    public fun fetchEssenceMessages(
        groupUin: Long,
        pageIndex: Int = 0,
        pageSize: Int = 20,
    ): Promise<JsEssenceMessageResult> = scope.promise {
        client.groups.fetchEssenceMessages(groupUin, pageIndex, pageSize).toJs()
    }

    public fun fetchAnnouncements(groupUin: Long): Promise<Array<JsGroupAnnouncement>> = scope.promise {
        client.groups.fetchAnnouncements(groupUin).map { it.toJs() }.toTypedArray()
    }

    public fun sendAnnouncement(
        groupUin: Long,
        content: String,
        image: JsMediaSource? = null,
        imageFormat: String? = null,
        showEditCard: Boolean = false,
        showTipWindow: Boolean = true,
        confirmRequired: Boolean = true,
        isPinned: Boolean = false,
    ): Promise<String> = scope.promise {
        client.groups.sendAnnouncement(
            groupUin = groupUin,
            content = content,
            image = image?.asKotlin(),
            imageFormat = imageFormat?.toImageFormat(),
            showEditCard = showEditCard,
            showTipWindow = showTipWindow,
            confirmRequired = confirmRequired,
            isPinned = isPinned,
        )
    }

    public fun deleteAnnouncement(groupUin: Long, announcementId: String): Promise<Unit> = scope.promise {
        client.groups.deleteAnnouncement(groupUin, announcementId)
    }

    public fun fetchNotifications(
        isFiltered: Boolean = false,
        startSequence: Long? = null,
        count: Int = 20,
    ): Promise<JsGroupNotificationsPage> = scope.promise {
        val (notifications, nextSequence) = client.groups.fetchNotifications(
            isFiltered = isFiltered,
            startSequence = startSequence,
            count = count,
        )
        JsGroupNotificationsPage(
            notifications = notifications.map { it.toJs() }.toTypedArray(),
            nextSequence = nextSequence,
        )
    }

    public fun setJoinRequest(
        groupUin: Long,
        notificationSeq: Long,
        isFiltered: Boolean = false,
        accept: Boolean = true,
        reason: String = "",
        eventType: Int = 1,
    ): Promise<Unit> = scope.promise {
        client.groups.setJoinRequest(
            groupUin = groupUin,
            notificationSeq = notificationSeq,
            isFiltered = isFiltered,
            accept = accept,
            reason = reason,
            eventType = eventType,
        )
    }

    public fun setGroupRequest(
        groupUin: Long,
        sequence: Long,
        eventType: Int,
        accept: Boolean,
        isFiltered: Boolean = false,
        reason: String = "",
    ): Promise<Unit> = scope.promise {
        client.groups.setGroupRequest(
            groupUin = groupUin,
            sequence = sequence,
            eventType = eventType,
            accept = accept,
            isFiltered = isFiltered,
            reason = reason,
        )
    }

    public fun setGroupInvitation(
        groupUin: Long,
        invitationSeq: Long,
        accept: Boolean,
    ): Promise<Unit> = scope.promise {
        client.groups.setGroupInvitation(groupUin, invitationSeq, accept)
    }
}
