package org.ntqqrev.acidify.api

import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.*
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.exception.WebApiException
import org.ntqqrev.acidify.internal.json.*
import org.ntqqrev.acidify.internal.service.group.*
import org.ntqqrev.acidify.internal.service.message.FetchGroupMessages
import org.ntqqrev.acidify.internal.util.MediaSourceMetadata
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.unescapeHttp
import org.ntqqrev.acidify.model.*
import org.ntqqrev.acidify.model.message.EssenceMessage
import org.ntqqrev.acidify.model.message.EssenceMessageResult
import org.ntqqrev.acidify.model.message.EssenceSegment
import org.ntqqrev.acidify.model.message.ImageFormat
import org.ntqqrev.acidify.spi.MediaSource
import org.ntqqrev.acidify.spi.MediaSource.Companion.toMediaSource
import org.ntqqrev.acidify.internal.proto.oidb.GroupNotification as ProtoGroupNotification

/**
 * Group management, members, reactions, essence messages, announcements, and join notifications.
 */
public class GroupApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    private val announcementJson = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    /**
     * Fetches the joined group list.
     */
    public suspend fun fetchGroups(): List<GroupInfo> =
        client.callService(FetchGroups)

    /**
     * Fetches all members of [groupUin] and records discovered `(uin, uid)` pairs.
     */
    public suspend fun fetchMembers(groupUin: Long): List<GroupMemberInfo> {
        var cookie: ByteArray? = null
        val memberDataResult = mutableListOf<GroupMemberInfo>()
        do {
            val resp = client.callService(FetchGroupMembers, FetchGroupMembers.Req(groupUin, cookie))
            cookie = resp.cookie
            memberDataResult += resp.memberDataList
        } while (cookie != null)
        client.config.identityResolver.recordAll(memberDataResult.map { it.uin to it.uid })
        return memberDataResult
    }

    /**
     * Fetches the Lv1~100 level title table and chat display flags for [groupUin].
     */
    public suspend fun fetchMemberLevelInfo(groupUin: Long): GroupMemberLevelInfo =
        client.callService(FetchGroupMemberLevelInfo, groupUin)

    /**
     * Renames group [groupUin] to [name].
     */
    public suspend fun setName(groupUin: Long, name: String) {
        client.callService(SetGroupName, SetGroupName.Req(groupUin, name))
    }

    /**
     * Uploads and updates the avatar of group [groupUin] from [source].
     */
    public suspend fun setAvatar(groupUin: Long, source: MediaSource) {
        val metadata = MediaSourceMetadata.from(source)
        client.highway.uploadGroupAvatar(groupUin, source, metadata.md5)
    }

    /**
     * Uploads and updates the avatar of group [groupUin] from raw [data].
     */
    public suspend fun setAvatar(groupUin: Long, data: ByteArray) {
        setAvatar(groupUin, data.toMediaSource())
    }

    /**
     * Sets the group card (nickname in group) of [memberUin] in [groupUin].
     */
    public suspend fun setMemberCard(groupUin: Long, memberUin: Long, card: String) {
        val memberUid = resolveMemberUid(groupUin, memberUin)
        client.callService(SetMemberCard, SetMemberCard.Req(groupUin, memberUid, card))
    }

    /**
     * Sets the special title of [memberUin] in [groupUin]. Must not exceed 18 UTF-8 bytes.
     */
    public suspend fun setMemberSpecialTitle(groupUin: Long, memberUin: Long, specialTitle: String) {
        require(specialTitle.encodeToByteArray().size <= 18) {
            "Special title length cannot exceed 18 bytes"
        }
        val memberUid = resolveMemberUid(groupUin, memberUin)
        client.callService(SetMemberTitle, SetMemberTitle.Req(groupUin, memberUid, specialTitle))
    }

    /**
     * Grants or revokes admin privileges for [memberUin] in [groupUin].
     */
    public suspend fun setMemberAdmin(groupUin: Long, memberUin: Long, isAdmin: Boolean) {
        val memberUid = resolveMemberUid(groupUin, memberUin)
        client.callService(SetMemberAdmin, SetMemberAdmin.Req(groupUin, memberUid, isAdmin))
    }

    /**
     * Mutes [memberUin] in [groupUin] for [durationSeconds] (`0` unmutes).
     */
    public suspend fun setMemberMute(groupUin: Long, memberUin: Long, durationSeconds: Int) {
        val memberUid = resolveMemberUid(groupUin, memberUin)
        client.callService(SetMemberMute, SetMemberMute.Req(groupUin, memberUid, durationSeconds))
    }

    /**
     * Fetches whether whole-group mute is currently enabled in [groupUin].
     */
    public suspend fun fetchWholeMute(groupUin: Long): Boolean =
        client.callService(FetchGroupExtraInfo, groupUin).isWholeMuted

    /**
     * Enables or disables whole-group mute in [groupUin].
     */
    public suspend fun setWholeMute(groupUin: Long, isMute: Boolean) {
        client.callService(SetGroupWholeMute, SetGroupWholeMute.Req(groupUin, isMute))
    }

    /**
     * Kicks [memberUin] from [groupUin].
     */
    public suspend fun kickMember(
        groupUin: Long,
        memberUin: Long,
        rejectAddRequest: Boolean = false,
        reason: String = "",
    ) {
        val memberUid = resolveMemberUid(groupUin, memberUin)
        client.callService(KickMember, KickMember.Req(groupUin, memberUid, rejectAddRequest, reason))
    }

    /**
     * Leaves [groupUin].
     */
    public suspend fun quit(groupUin: Long) {
        client.callService(QuitGroup, QuitGroup.Req(groupUin))
    }

    /**
     * Updates the message notification mask policy for [groupUin].
     */
    public suspend fun setMsgMask(groupUin: Long, mask: GroupMsgMask) {
        client.callService(SetGroupMsgMask, SetGroupMsgMask.Req(groupUin, mask))
    }

    /**
     * Sends a group nudge (poke) to [targetUin] in [groupUin].
     */
    public suspend fun sendNudge(groupUin: Long, targetUin: Long) {
        client.callService(SendGroupNudge, SendGroupNudge.Req(groupUin, targetUin))
    }

    /**
     * Adds or removes an emoji reaction on group message [sequence] in [groupUin].
     */
    public suspend fun setReaction(
        groupUin: Long,
        sequence: Long,
        code: String,
        type: Int = 1,
        isAdd: Boolean = true,
    ) {
        client.callService(
            if (isAdd) SetGroupMessageReaction.Add else SetGroupMessageReaction.Remove,
            SetGroupMessageReaction.Req(groupUin, sequence, code, type),
        )
    }

    /**
     * Fetches all users who reacted with [code] (of [type]) to message [sequence] in [groupUin].
     */
    public suspend fun fetchReactionUsers(
        groupUin: Long,
        sequence: Long,
        code: String,
        type: Int = 1,
        count: Int = 50,
    ): List<GroupMessageReactionUser> {
        require(code.isNotEmpty()) { "code cannot be empty" }
        var cookie: String? = null
        val users = mutableListOf<GroupMessageReactionUser>()
        val seenUins = mutableSetOf<Long>()
        while (true) {
            val resp = client.callService(
                FetchGroupMessageReactionUsers,
                FetchGroupMessageReactionUsers.Req(
                    groupUin = groupUin,
                    sequence = sequence,
                    code = code,
                    type = type,
                    count = count,
                    cookie = cookie,
                ),
            )
            for (user in resp.users) {
                if (seenUins.add(user.uin)) {
                    users += user
                }
            }
            val nextCookie = resp.cookie
            if (resp.isEnd || nextCookie == null || nextCookie == cookie) {
                break
            }
            cookie = nextCookie
        }
        return users
    }

    /**
     * Sets or unsets message [sequence] in [groupUin] as an essence message.
     *
     * When [random] is provided, skips fetching the message from history.
     */
    public suspend fun setEssenceMessage(
        groupUin: Long,
        sequence: Long,
        isSet: Boolean,
        random: Int? = null,
    ) {
        val resolvedRandom = random ?: run {
            val messages = client.callService(
                FetchGroupMessages,
                FetchGroupMessages.Req(
                    groupUin = groupUin,
                    startSequence = sequence,
                    endSequence = sequence,
                ),
            )
            (messages.firstOrNull { it.contentHead.sequence == sequence } ?: messages.firstOrNull())
                ?.contentHead
                ?.random
                ?.toInt()
                ?: throw IllegalStateException("Message $sequence not found in group $groupUin; cannot obtain random field")
        }
        client.callService(
            if (isSet) SetGroupEssenceMessage.Set else SetGroupEssenceMessage.Unset,
            SetGroupEssenceMessage.Req(groupUin, sequence, resolvedRandom),
        )
    }

    /**
     * Fetches a page of essence messages in [groupUin].
     */
    public suspend fun fetchEssenceMessages(
        groupUin: Long,
        pageIndex: Int = 0,
        pageSize: Int = 20,
    ): EssenceMessageResult {
        val response = client.httpClient.get("https://qun.qq.com/cgi-bin/group_digest/digest_list") {
            withBkn()
            parameter("random", 7800)
            parameter("X-CROSS-ORIGIN", "fetch")
            parameter("group_code", groupUin)
            parameter("page_start", pageIndex)
            parameter("page_limit", pageSize)
            withCookies("qun.qq.com")
        }
        if (!response.status.isSuccess()) {
            throw WebApiException("Failed to fetch group essence messages", response.status.value)
        }
        val essenceResp = response.body<GroupEssenceResponse>()
        if (essenceResp.retcode != 0) {
            throw WebApiException(
                essenceResp.retmsg.ifEmpty { "Failed to fetch group essence messages" },
                essenceResp.retcode,
            )
        }
        val msgList = essenceResp.data.msgList ?: emptyList()
        return EssenceMessageResult(
            messages = msgList.mapNotNull { it.toEssenceMessage(groupUin) },
            isEnd = essenceResp.data.isEnd,
        )
    }

    /**
     * Fetches all announcements in [groupUin].
     */
    public suspend fun fetchAnnouncements(groupUin: Long): List<GroupAnnouncement> {
        val allFeeds = mutableListOf<GroupAnnounceFeed>()
        var instFeeds: List<GroupAnnounceFeed>? = null
        val visitedCursors = mutableSetOf<Int>()
        var startIndex = -1

        val [cookie, bkn] = fetchAnnouncementAuth()
        while (visitedCursors.add(startIndex)) {
            val response = client.httpClient.post("https://web.qun.qq.com/cgi-bin/announce/list_announce") {
                header(HttpHeaders.Cookie, cookie)
                setBody(
                    FormDataContent(
                        Parameters.build {
                            append("bkn", bkn.toString())
                            append("qid", groupUin.toString())
                            append("ft", "23")
                            append("s", startIndex.toString())
                            append("n", "20")
                            append("ni", if (instFeeds == null) "1" else "0")
                            append("i", "1")
                        },
                    ),
                )
            }
            if (!response.status.isSuccess()) {
                throw WebApiException("Failed to fetch group announcements", response.status.value)
            }
            val announceResp = announcementJson.decodeFromString<GroupAnnounceResponse>(response.bodyAsText())
            if (announceResp.errorCode != 0) {
                throw WebApiException(
                    announceResp.errorMessage.unescapeHttp().ifEmpty { "Failed to fetch group announcements" },
                    announceResp.errorCode,
                )
            }
            if (instFeeds == null) {
                instFeeds = announceResp.inst
            }
            allFeeds += announceResp.feeds
            val nextIndex = announceResp.nextIndex
            if (nextIndex <= 0 || announceResp.feeds.isEmpty()) {
                break
            }
            startIndex = nextIndex
        }

        return (allFeeds + (instFeeds ?: emptyList()))
            .distinctBy { it.noticeId }
            .sortedWith(
                compareByDescending<GroupAnnounceFeed> { it.pinned != 0 }
                    .thenByDescending { it.publishTime },
            )
            .map { feed ->
                GroupAnnouncement(
                    groupUin = groupUin,
                    announcementId = feed.noticeId,
                    senderId = feed.senderId,
                    time = feed.publishTime,
                    content = feed.message.text.unescapeHttp(),
                    imageUrl = feed.message.images.firstOrNull()?.let {
                        "https://gdynamic.qpic.cn/gdynamic/${it.id}/0"
                    },
                    showEditCard = feed.settings.showEditCard == 1,
                    showTipWindow = feed.settings.tipWindowType == 1,
                    confirmRequired = feed.settings.confirmRequired == 1,
                    isPinned = feed.pinned != 0,
                    showToNewMember = feed.type == 20,
                )
            }
    }

    /**
     * Publishes a new announcement in [groupUin] and returns its announcement ID.
     */
    public suspend fun sendAnnouncement(
        groupUin: Long,
        content: String,
        image: MediaSource? = null,
        imageFormat: ImageFormat? = null,
        showEditCard: Boolean = false,
        showTipWindow: Boolean = true,
        confirmRequired: Boolean = true,
        isPinned: Boolean = false,
    ): String {
        val (cookie, bkn) = fetchAnnouncementAuth()
        val announceImage = if (image != null) {
            val imageData = image.readByteArrayAsync()
            val resolvedFormat = imageFormat ?: detectImageFormat(imageData)
            ?: throw IllegalArgumentException("imageFormat is required when image format cannot be detected")
            uploadGroupAnnouncementImage(groupUin, imageData, resolvedFormat, cookie, bkn)
        } else {
            null
        }

        val response = client.httpClient.post("https://web.qun.qq.com/cgi-bin/announce/add_qun_notice") {
            header(HttpHeaders.Cookie, cookie)
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("bkn", bkn.toString())
                        append("qid", groupUin.toString())
                        append("text", content)
                        append("pinned", if (isPinned) "1" else "0")
                        append("type", "1")
                        announceImage?.let {
                            append("pic", it.id)
                            append("imgWidth", it.width)
                            append("imgHeight", it.height)
                        }
                        append(
                            "settings",
                            Json.encodeToString(
                                buildJsonObject {
                                    put("is_show_edit_card", if (showEditCard) 1 else 0)
                                    put("tip_window_type", if (showTipWindow) 1 else 0)
                                    put("confirm_required", if (confirmRequired) 1 else 0)
                                },
                            ),
                        )
                    },
                ),
            )
        }

        if (!response.status.isSuccess()) {
            throw WebApiException("Failed to send group announcement", response.status.value)
        }
        val sendResp = announcementJson.decodeFromString<GroupAnnounceSendResponse>(response.bodyAsText())
        if (sendResp.errorCode != 0) {
            throw WebApiException(
                sendResp.errorMessage.unescapeHttp().ifEmpty { "Failed to send group announcement" },
                sendResp.errorCode,
            )
        }
        return sendResp.noticeId
    }

    /**
     * Publishes a new announcement in [groupUin] with raw [imageData] and returns its announcement ID.
     */
    public suspend fun sendAnnouncement(
        groupUin: Long,
        content: String,
        imageData: ByteArray,
        imageFormat: ImageFormat? = null,
        showEditCard: Boolean = false,
        showTipWindow: Boolean = true,
        confirmRequired: Boolean = true,
        isPinned: Boolean = false,
    ): String = sendAnnouncement(
        groupUin = groupUin,
        content = content,
        image = imageData.toMediaSource(),
        imageFormat = imageFormat,
        showEditCard = showEditCard,
        showTipWindow = showTipWindow,
        confirmRequired = confirmRequired,
        isPinned = isPinned,
    )

    /**
     * Deletes group announcement [announcementId] in [groupUin].
     */
    public suspend fun deleteAnnouncement(groupUin: Long, announcementId: String) {
        val [cookie, bkn] = fetchAnnouncementAuth()
        val response = client.httpClient.post("https://web.qun.qq.com/cgi-bin/announce/del_feed") {
            header(HttpHeaders.Cookie, cookie)
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("bkn", bkn.toString())
                        append("qid", groupUin.toString())
                        append("fid", announcementId)
                        append("op", "1")
                        append("ft", "23")
                    },
                ),
            )
        }
        if (!response.status.isSuccess()) {
            throw WebApiException("Failed to delete group announcement", response.status.value)
        }
        val deleteResp = announcementJson.decodeFromString<GroupAnnounceDeleteResponse>(response.bodyAsText())
        if (deleteResp.errorCode != 0) {
            throw WebApiException(
                deleteResp.errorMessage.unescapeHttp().ifEmpty { "Failed to delete group announcement" },
                deleteResp.errorCode,
            )
        }
    }

    /**
     * Fetches group notifications (join requests, admin changes, kicks, quits, invitations)
     * along with the next pagination sequence (or `null` if no further pages).
     */
    public suspend fun fetchNotifications(
        isFiltered: Boolean = false,
        startSequence: Long? = null,
        count: Int = 20,
    ): Pair<List<GroupNotification>, Long?> = coroutineScope {
        val resp = client.callService(
            if (isFiltered) FetchGroupNotifications.Filtered else FetchGroupNotifications.Normal,
            FetchGroupNotifications.Req(startSequence ?: 0L, count),
        )
        val notifications = resp.notifications.map { raw ->
            async {
                try {
                    parseNotification(raw, isFiltered)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
        }.awaitAll().filterNotNull()
        notifications to resp.nextSequence.takeIf { it != 0L }
    }

    /**
     * Accepts or rejects a group join request ([notificationSeq]) in [groupUin].
     */
    public suspend fun setJoinRequest(
        groupUin: Long,
        notificationSeq: Long,
        isFiltered: Boolean = false,
        accept: Boolean = true,
        reason: String = "",
        eventType: Int = 1,
    ) {
        setGroupRequest(
            groupUin = groupUin,
            sequence = notificationSeq,
            eventType = eventType,
            accept = accept,
            isFiltered = isFiltered,
            reason = reason,
        )
    }

    /**
     * Responds to a group request notification (`eventType = 1` for join requests, `2` for group invitations,
     * `22` for invited join requests).
     */
    public suspend fun setGroupRequest(
        groupUin: Long,
        sequence: Long,
        eventType: Int,
        accept: Boolean,
        isFiltered: Boolean = false,
        reason: String = "",
    ) {
        client.callService(
            if (isFiltered) SetGroupRequest.Filtered else SetGroupRequest.Normal,
            SetGroupRequest.Req(
                groupUin = groupUin,
                sequence = sequence,
                eventType = eventType,
                accept = if (accept) 1 else 2,
                reason = reason,
            ),
        )
    }

    /**
     * Accepts or rejects an invitation for the current account to join [groupUin].
     */
    public suspend fun setGroupInvitation(
        groupUin: Long,
        invitationSeq: Long,
        accept: Boolean,
    ) {
        client.callService(
            SetGroupRequest.Normal,
            SetGroupRequest.Req(
                groupUin = groupUin,
                sequence = invitationSeq,
                eventType = 2,
                accept = if (accept) 1 else 2,
                reason = "",
            ),
        )
    }

    private suspend fun resolveMemberUid(groupUin: Long, memberUin: Long): String {
        if (memberUin == client.session.uin && client.session.uid.isNotEmpty()) {
            return client.session.uid
        }
        client.config.identityResolver.resolveUid(memberUin, groupHint = groupUin)
            ?.takeIf { it.isNotEmpty() }
            ?.let { return it }
        val members = fetchMembers(groupUin)
        return members.firstOrNull { it.uin == memberUin }?.uid
            ?: client.config.identityResolver.resolveUid(memberUin, groupHint = groupUin)?.takeIf { it.isNotEmpty() }
            ?: throw NoSuchElementException("Unable to resolve uid for member $memberUin in group $groupUin")
    }

    private suspend fun fetchAnnouncementAuth(): Pair<String, Int> {
        val psKey = client.ticket.getPSKey("qun.qq.com")
        val cookie = "uin=o${client.uin}; p_skey=$psKey; p_uin=o${client.uin}"
        val bkn = computeAnnouncementBkn(psKey)
        return cookie to bkn
    }

    private fun computeAnnouncementBkn(psKey: String): Int {
        var hash = 5381
        for (element in psKey.take(10)) {
            hash += (hash shl 5) + element.code
        }
        return hash and 0x7fffffff
    }

    private suspend fun uploadGroupAnnouncementImage(
        groupUin: Long,
        imageData: ByteArray,
        imageFormat: ImageFormat,
        cookie: String,
        bkn: Int,
    ): GroupAnnounceFeed.Message.Image {
        val response = client.httpClient.post("https://web.qun.qq.com/cgi-bin/announce/upload_img") {
            header(HttpHeaders.Cookie, cookie)
            setBody(
                MultiPartFormDataContent(
                    formData {
                        append("bkn", bkn.toString())
                        append("m", "0")
                        append("source", "troopNotice")
                        append("qid", groupUin.toString())
                        append(
                            "pic_up",
                            imageData,
                            Headers.build {
                                append(
                                    HttpHeaders.ContentDisposition,
                                    "filename=\"group-announcement.${imageFormat.ext}\"",
                                )
                                append(HttpHeaders.ContentType, imageFormat.toContentType().toString())
                            },
                        )
                    },
                ),
            )
        }
        if (!response.status.isSuccess()) {
            throw WebApiException("Failed to upload group announcement image", response.status.value)
        }
        val uploadResp = announcementJson.decodeFromString<GroupAnnounceUploadResponse>(response.bodyAsText())
        if (uploadResp.errorCode != 0) {
            throw WebApiException(
                uploadResp.errorMessage.unescapeHttp().ifEmpty { "Failed to upload group announcement image" },
                uploadResp.errorCode,
            )
        }
        if (uploadResp.imageInfo.isEmpty()) {
            throw WebApiException("Failed to upload group announcement image: empty image info", uploadResp.errorCode)
        }
        return announcementJson.decodeFromString(uploadResp.imageInfo.unescapeHttp())
    }

    private suspend fun resolveNotificationUin(uid: String): Long {
        if (uid.isEmpty()) return 0L
        if (uid == client.session.uid && client.session.uin != 0L) {
            return client.session.uin
        }
        return client.contacts.resolveUin(uid)
    }

    private suspend fun parseNotification(
        raw: ProtoGroupNotification,
        isFiltered: Boolean,
    ): GroupNotification? {
        val sequence = raw.sequence
        val notifyType = raw.notifyType
        val requestState = RequestState.from(raw.requestState)
        val groupUin = raw.group.groupUin
        val groupName = raw.group.groupName
        val time = raw.time
        val comment = raw.comment
        val warningTips = raw.warningTips
        val invitationExt = raw.invitationExt?.let {
            GroupNotification.InvitationExt(
                srcType = it.srcType,
                groupUin = it.groupUin,
                waitStatus = GroupNotification.InvitationExt.WaitStatus.from(it.waitStatus),
            )
        }
        val suspiciousCode = if (raw.joinGroupTransInfo.isNotEmpty()) {
            runCatching {
                raw.joinGroupTransInfo.pbDecode<ProtoGroupNotification.GroupNotifyTransInfo>().suspiciousCode
            }.getOrDefault(0L)
        } else {
            0L
        }

        val user1Uid = raw.user1.uid.takeIf { it.isNotEmpty() }
        val user2Uid = raw.user2?.uid?.takeIf { it.isNotEmpty() }
        val user3Uid = raw.user3?.uid?.takeIf { it.isNotEmpty() }

        return when (notifyType) {
            1 -> {
                val initiatorUid = user1Uid ?: return null
                val initiatorUin = resolveNotificationUin(initiatorUid)
                val operatorUid = user2Uid ?: user3Uid
                val operatorUin = operatorUid?.let { resolveNotificationUin(it) }
                GroupNotification.JoinRequest(
                    groupUin = groupUin,
                    notificationSeq = sequence,
                    isFiltered = isFiltered,
                    initiatorUin = initiatorUin,
                    initiatorUid = initiatorUid,
                    state = requestState,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                    comment = comment,
                    groupName = groupName,
                    time = time,
                    warningTips = warningTips,
                    suspiciousCode = suspiciousCode,
                )
            }

            2 -> {
                val initiatorUid = user2Uid ?: user1Uid ?: return null
                val initiatorUin = resolveNotificationUin(initiatorUid)
                val operatorUid = user3Uid
                val operatorUin = operatorUid?.let { resolveNotificationUin(it) }
                GroupNotification.Invitation(
                    groupUin = groupUin,
                    notificationSeq = sequence,
                    initiatorUin = initiatorUin,
                    initiatorUid = initiatorUid,
                    state = requestState,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                    comment = comment,
                    groupName = groupName,
                    time = time,
                    isFiltered = isFiltered,
                    warningTips = warningTips,
                    invitationExt = invitationExt,
                )
            }

            3, 16 -> {
                val targetUid = user1Uid ?: return null
                val operatorUid = user2Uid ?: user3Uid ?: return null
                val targetUin = resolveNotificationUin(targetUid)
                val operatorUin = resolveNotificationUin(operatorUid)
                GroupNotification.AdminChange(
                    groupUin = groupUin,
                    notificationSeq = sequence,
                    targetUserUin = targetUin,
                    targetUserUid = targetUid,
                    isSet = notifyType == 3,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                    groupName = groupName,
                    time = time,
                    isFiltered = isFiltered,
                    warningTips = warningTips,
                )
            }

            15 -> {
                val targetUid = user1Uid ?: client.session.uid
                val targetUin = if (targetUid.isNotEmpty()) resolveNotificationUin(targetUid) else client.session.uin
                val operatorUid = user2Uid ?: user3Uid ?: ""
                val operatorUin = if (operatorUid.isNotEmpty()) resolveNotificationUin(operatorUid) else 0L
                GroupNotification.AdminChange(
                    groupUin = groupUin,
                    notificationSeq = sequence,
                    targetUserUin = targetUin,
                    targetUserUid = targetUid,
                    isSet = false,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                    groupName = groupName,
                    time = time,
                    isFiltered = isFiltered,
                    warningTips = warningTips,
                )
            }

            6 -> {
                val targetUid = user1Uid ?: return null
                val operatorUid = user2Uid ?: user3Uid ?: return null
                val targetUin = resolveNotificationUin(targetUid)
                val operatorUin = resolveNotificationUin(operatorUid)
                GroupNotification.Kick(
                    groupUin = groupUin,
                    notificationSeq = sequence,
                    targetUserUin = targetUin,
                    targetUserUid = targetUid,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                    groupName = groupName,
                    time = time,
                    isFiltered = isFiltered,
                    warningTips = warningTips,
                )
            }

            7 -> {
                val targetUid = user1Uid ?: client.session.uid
                val targetUin = if (targetUid.isNotEmpty()) resolveNotificationUin(targetUid) else client.session.uin
                val operatorUid = user2Uid ?: user3Uid ?: ""
                val operatorUin = if (operatorUid.isNotEmpty()) resolveNotificationUin(operatorUid) else 0L
                GroupNotification.Kick(
                    groupUin = groupUin,
                    notificationSeq = sequence,
                    targetUserUin = targetUin,
                    targetUserUid = targetUid,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                    groupName = groupName,
                    time = time,
                    isFiltered = isFiltered,
                    warningTips = warningTips,
                )
            }

            8 -> {
                val operatorUid = user3Uid ?: user2Uid ?: user1Uid
                val operatorUin = operatorUid?.let { resolveNotificationUin(it) }
                GroupNotification.Disband(
                    groupUin = groupUin,
                    notificationSeq = sequence,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                    groupName = groupName,
                    time = time,
                    isFiltered = isFiltered,
                    warningTips = warningTips,
                )
            }

            10 -> {
                val targetUid = user2Uid ?: user1Uid ?: return null
                val targetUin = resolveNotificationUin(targetUid)
                val initiatorUid = user1Uid?.takeIf { it != targetUid }
                val initiatorUin = initiatorUid?.let { resolveNotificationUin(it) }
                GroupNotification.InvitationRefused(
                    groupUin = groupUin,
                    notificationSeq = sequence,
                    targetUserUin = targetUin,
                    targetUserUid = targetUid,
                    initiatorUin = initiatorUin,
                    initiatorUid = initiatorUid,
                    comment = comment,
                    groupName = groupName,
                    time = time,
                    isFiltered = isFiltered,
                    warningTips = warningTips,
                    invitationExt = invitationExt,
                )
            }

            11 -> {
                val targetUid = user1Uid ?: client.session.uid
                val targetUin = if (targetUid.isNotEmpty()) resolveNotificationUin(targetUid) else client.session.uin
                val operatorUid = user3Uid ?: user2Uid
                val operatorUin = operatorUid?.let { resolveNotificationUin(it) }
                GroupNotification.JoinRequestRefused(
                    groupUin = groupUin,
                    notificationSeq = sequence,
                    targetUserUin = targetUin,
                    targetUserUid = targetUid,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                    comment = comment,
                    groupName = groupName,
                    time = time,
                    isFiltered = isFiltered,
                    warningTips = warningTips,
                    invitationExt = invitationExt,
                )
            }

            12 -> {
                val targetUid = user2Uid ?: user1Uid ?: return null
                val targetUin = resolveNotificationUin(targetUid)
                val invitorUid = user1Uid?.takeIf { it != targetUid }
                val invitorUin = invitorUid?.let { resolveNotificationUin(it) }
                val operatorUid = user3Uid
                val operatorUin = operatorUid?.let { resolveNotificationUin(it) }
                GroupNotification.Joined(
                    groupUin = groupUin,
                    notificationSeq = sequence,
                    targetUserUin = targetUin,
                    targetUserUid = targetUid,
                    byAdministrator = false,
                    invitorUin = invitorUin,
                    invitorUid = invitorUid,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                    comment = comment,
                    groupName = groupName,
                    time = time,
                    isFiltered = isFiltered,
                    warningTips = warningTips,
                    invitationExt = invitationExt,
                )
            }

            13 -> {
                val targetUid = user1Uid ?: return null
                val targetUin = resolveNotificationUin(targetUid)
                GroupNotification.Quit(
                    groupUin = groupUin,
                    notificationSeq = sequence,
                    targetUserUin = targetUin,
                    targetUserUid = targetUid,
                    groupName = groupName,
                    time = time,
                    isFiltered = isFiltered,
                    warningTips = warningTips,
                )
            }

            17, 19 -> {
                val oldOwnerUid = user1Uid ?: return null
                val newOwnerUid = user2Uid ?: return null
                val oldOwnerUin = resolveNotificationUin(oldOwnerUid)
                val newOwnerUin = resolveNotificationUin(newOwnerUid)
                GroupNotification.Transfer(
                    groupUin = groupUin,
                    notificationSeq = sequence,
                    oldOwnerUin = oldOwnerUin,
                    oldOwnerUid = oldOwnerUid,
                    newOwnerUin = newOwnerUin,
                    newOwnerUid = newOwnerUid,
                    groupName = groupName,
                    time = time,
                    isFiltered = isFiltered,
                    warningTips = warningTips,
                )
            }

            22 -> {
                val targetUid = user1Uid ?: return null
                val initiatorUid = user2Uid ?: return null
                val targetUin = resolveNotificationUin(targetUid)
                val initiatorUin = resolveNotificationUin(initiatorUid)
                val operatorUid = user3Uid
                val operatorUin = operatorUid?.let { resolveNotificationUin(it) }
                GroupNotification.InvitedJoinRequest(
                    groupUin = groupUin,
                    notificationSeq = sequence,
                    initiatorUin = initiatorUin,
                    initiatorUid = initiatorUid,
                    targetUserUin = targetUin,
                    targetUserUid = targetUid,
                    state = requestState,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                    comment = comment,
                    groupName = groupName,
                    time = time,
                    isFiltered = isFiltered,
                    warningTips = warningTips,
                    invitationExt = invitationExt,
                    suspiciousCode = suspiciousCode,
                )
            }

            35 -> {
                val targetUid = user1Uid ?: return null
                val targetUin = resolveNotificationUin(targetUid)
                val operatorUid = user3Uid ?: user2Uid
                val operatorUin = operatorUid?.let { resolveNotificationUin(it) }
                val invitorUid = if (user3Uid != null) user2Uid else null
                val invitorUin = invitorUid?.let { resolveNotificationUin(it) }
                GroupNotification.Joined(
                    groupUin = groupUin,
                    notificationSeq = sequence,
                    targetUserUin = targetUin,
                    targetUserUid = targetUid,
                    byAdministrator = true,
                    invitorUin = invitorUin,
                    invitorUid = invitorUid,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                    comment = comment,
                    groupName = groupName,
                    time = time,
                    isFiltered = isFiltered,
                    warningTips = warningTips,
                    invitationExt = invitationExt,
                )
            }

            else -> null
        }
    }

    private suspend fun HttpRequestBuilder.withCookies(domain: String) {
        header(
            HttpHeaders.Cookie,
            client.ticket.getCookies(domain).entries.joinToString("; ") { (k, v) -> "$k=$v" },
        )
    }

    private suspend fun HttpRequestBuilder.withBkn() {
        parameter("bkn", client.ticket.getCsrfToken())
    }
}

private fun GroupEssenceMsgItem.toEssenceMessage(groupUin: Long): EssenceMessage? = EssenceMessage(
    groupUin = groupUin,
    messageSeq = msgSeq,
    messageTime = senderTime,
    senderUin = senderUin.toLongOrNull() ?: 0L,
    senderName = senderNick,
    operatorUin = addDigestUin.toLongOrNull() ?: 0L,
    operatorName = addDigestNick,
    operationTime = addDigestTime,
    segments = msgContent.mapNotNull { element ->
        val msgType = element["msg_type"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
        when (msgType) {
            1 -> EssenceSegment.Text(element["text"]?.jsonPrimitive?.content ?: "")
            2 -> EssenceSegment.Face(element["face_index"]?.jsonPrimitive?.intOrNull ?: 0)
            3 -> EssenceSegment.Image(element["image_url"]?.jsonPrimitive?.content ?: "")
            4 -> EssenceSegment.Video(element["file_thumbnail_url"]?.jsonPrimitive?.content ?: "")
            else -> null
        }
    },
).takeIf { it.segments.isNotEmpty() }

private fun ImageFormat.toContentType(): ContentType = when (this) {
    ImageFormat.PNG -> ContentType.Image.PNG
    ImageFormat.GIF -> ContentType.Image.GIF
    ImageFormat.JPEG -> ContentType.Image.JPEG
    ImageFormat.BMP -> ContentType.parse("image/bmp")
    ImageFormat.WEBP -> ContentType.parse("image/webp")
    ImageFormat.TIFF -> ContentType.parse("image/tiff")
}

private fun detectImageFormat(bytes: ByteArray): ImageFormat? {
    if (bytes.size >= 8 &&
        bytes[0] == 0x89.toByte() &&
        bytes[1] == 0x50.toByte() &&
        bytes[2] == 0x4E.toByte() &&
        bytes[3] == 0x47.toByte()
    ) {
        return ImageFormat.PNG
    }
    if (bytes.size >= 6 &&
        bytes[0] == 0x47.toByte() &&
        bytes[1] == 0x49.toByte() &&
        bytes[2] == 0x46.toByte() &&
        bytes[3] == 0x38.toByte()
    ) {
        return ImageFormat.GIF
    }
    if (bytes.size >= 3 &&
        bytes[0] == 0xFF.toByte() &&
        bytes[1] == 0xD8.toByte() &&
        bytes[2] == 0xFF.toByte()
    ) {
        return ImageFormat.JPEG
    }
    if (bytes.size >= 12 &&
        bytes[0] == 0x52.toByte() &&
        bytes[1] == 0x49.toByte() &&
        bytes[2] == 0x46.toByte() &&
        bytes[3] == 0x46.toByte() &&
        bytes[8] == 0x57.toByte() &&
        bytes[9] == 0x45.toByte() &&
        bytes[10] == 0x42.toByte() &&
        bytes[11] == 0x50.toByte()
    ) {
        return ImageFormat.WEBP
    }
    if (bytes.size >= 2 &&
        bytes[0] == 0x42.toByte() &&
        bytes[1] == 0x4D.toByte()
    ) {
        return ImageFormat.BMP
    }
    if (bytes.size >= 4 &&
        ((bytes[0] == 0x49.toByte() && bytes[1] == 0x49.toByte() && bytes[2] == 0x2A.toByte() && bytes[3] == 0x00.toByte()) ||
                (bytes[0] == 0x4D.toByte() && bytes[1] == 0x4D.toByte() && bytes[2] == 0x00.toByte() && bytes[3] == 0x2A.toByte()))
    ) {
        return ImageFormat.TIFF
    }
    return null
}
