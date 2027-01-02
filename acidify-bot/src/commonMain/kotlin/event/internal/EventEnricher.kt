package org.ntqqrev.acidify.bot.event.internal

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.*
import org.ntqqrev.acidify.bot.Bot
import org.ntqqrev.acidify.bot.event.BotEvent
import org.ntqqrev.acidify.event.ProtocolEvent
import org.ntqqrev.acidify.model.GroupMemberRole
import org.ntqqrev.acidify.model.GroupNotification
import org.ntqqrev.acidify.model.Peer
import org.ntqqrev.acidify.model.RequestState
import kotlin.time.Clock

internal class EventEnricher(
    private val bot: Bot<*>,
) {
    private val logger = bot.client.createLogger("EventEnricher")
    private val collectJob = atomic<Job?>(null)
    private val enrichmentSupervisor = atomic<Job?>(null)

    fun start(scope: CoroutineScope) {
        if (collectJob.value?.isActive == true) return
        val supervisor = SupervisorJob(scope.coroutineContext[Job])
        enrichmentSupervisor.getAndSet(supervisor)?.cancel()
        val enrichmentScope = CoroutineScope(scope.coroutineContext + supervisor)

        val job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            bot.client.events.collect { event ->
                try {
                    handleProtocolEvent(event, enrichmentScope)
                } catch (e: Exception) {
                    if (e is CancellationException) {
                        currentCoroutineContext().ensureActive()
                    }
                    logger.e(e) { "Failed to enrich protocol event $event" }
                }
            }
        }
        collectJob.getAndSet(job)?.cancel()
    }

    suspend fun stop() {
        collectJob.getAndSet(null)?.cancelAndJoin()
        enrichmentSupervisor.getAndSet(null)?.cancelAndJoin()
    }

    private suspend fun handleProtocolEvent(
        event: ProtocolEvent,
        enrichmentScope: CoroutineScope,
    ) {
        when (event) {
            is ProtocolEvent.Disconnected -> {
                // Handled by ReconnectSupervisor.
            }

            is ProtocolEvent.SessionUpdated -> {
                bot.emitEvent(BotEvent.SessionUpdated(event.session))
            }

            is ProtocolEvent.MessageReceived -> {
                val msg = event.message
                val extra = msg.extraInfo
                if (msg.peer is Peer.Group && extra != null) {
                    bot.getCachedGroup(msg.peer.uin)
                        ?.getCachedMember(msg.senderUin)
                        ?.updateInfo { member ->
                            member.copy(
                                nickname = extra.nick.ifEmpty { member.nickname },
                                card = extra.groupCard,
                                role = extra.role,
                                specialTitle = extra.specialTitle,
                                level = extra.level,
                                lastSpokeAt = msg.timestamp,
                            )
                        }
                }
                bot.emitEvent(BotEvent.MessageReceive(msg))
            }

            is ProtocolEvent.DatalineMessageReceived -> {
                bot.emitEvent(BotEvent.DatalineMessageReceive(event.message))
            }

            is ProtocolEvent.MailNotificationReceived -> {
                bot.emitEvent(BotEvent.MailNotificationReceive(event.notification))
            }

            is ProtocolEvent.VoiceTranscribed -> {
                bot.emitEvent(
                    BotEvent.VoiceTranscribed(
                        requestId = event.requestId,
                        senderUin = event.senderUin,
                        fileId = event.fileId,
                        text = event.text,
                    ),
                )
            }

            is ProtocolEvent.MessageRecalled -> {
                val peer = resolveFriendPeer(event.peer)
                val senderUin = event.senderUin ?: resolveUinOrZero(event.senderUid)
                val operatorUin = event.operatorUin ?: resolveUinOrZero(event.operatorUid)
                bot.emitEvent(
                    BotEvent.MessageRecall(
                        peer = peer,
                        sequence = event.sequence,
                        senderUin = senderUin,
                        senderUid = event.senderUid,
                        operatorUin = operatorUin,
                        operatorUid = event.operatorUid,
                        displaySuffix = event.displaySuffix,
                    ),
                )
            }

            is ProtocolEvent.ReadReceipt -> when (val peer = event.peer) {
                is Peer.Friend -> {
                    val uid = peer.uid.orEmpty()
                    val uin = peer.uin.takeIf { it > 0L } ?: resolveUinOrZero(uid)
                    bot.emitEvent(
                        BotEvent.FriendMessageRead(
                            friendUin = uin,
                            friendUid = uid,
                            readSequence = event.readSequence,
                            readTime = event.readTime,
                        ),
                    )
                }

                is Peer.Group -> {
                    bot.emitEvent(
                        BotEvent.GroupMessageRead(
                            groupUin = peer.uin,
                            readSequence = event.readSequence,
                        ),
                    )
                }

                is Peer.Temp -> Unit
            }

            is ProtocolEvent.FriendRequestReceived -> {
                bot.emitEvent(
                    BotEvent.FriendRequest(
                        initiatorUin = event.initiatorUin,
                        initiatorUid = event.initiatorUid,
                        comment = event.comment,
                        via = event.via,
                    ),
                )
            }

            is ProtocolEvent.FriendNudge -> {
                bot.emitEvent(
                    BotEvent.FriendNudge(
                        userUin = event.userUin,
                        isSelfSend = event.isSelfSend,
                        isSelfReceive = event.isSelfReceive,
                        displayAction = event.displayAction,
                        displaySuffix = event.displaySuffix,
                        displayActionImgUrl = event.displayActionImgUrl,
                    ),
                )
            }

            is ProtocolEvent.FriendFileUploaded -> {
                val senderUin = event.senderUin.takeIf { it > 0L } ?: resolveUinOrZero(event.senderUid)
                val receiverUin = event.receiverUin.takeIf { it > 0L } ?: resolveUinOrZero(event.receiverUid)
                bot.emitEvent(
                    BotEvent.FriendFileUpload(
                        senderUin = senderUin,
                        senderUid = event.senderUid,
                        receiverUin = receiverUin,
                        receiverUid = event.receiverUid,
                        isSelf = event.isSelf,
                        fileId = event.fileId,
                        fileName = event.fileName,
                        fileSize = event.fileSize,
                        fileHash = event.fileHash,
                    ),
                )
            }

            is ProtocolEvent.FriendDoNotDisturbChanged -> {
                val friendUin = event.friendUin ?: resolveUinOrZero(event.friendUid)
                if (friendUin > 0L) {
                    bot.getCachedFriend(friendUin)?.updateInfo {
                        it.copy(isDoNotDisturb = event.enabled)
                    }
                }
                bot.emitEvent(
                    BotEvent.FriendDoNotDisturbChange(
                        friendUin = friendUin,
                        friendUid = event.friendUid,
                        enabled = event.enabled,
                    ),
                )
            }

            is ProtocolEvent.FriendSpecialCareChanged -> {
                val friendUin = event.friendUin ?: resolveUinOrZero(event.friendUid)
                if (friendUin > 0L) {
                    bot.getCachedFriend(friendUin)?.updateInfo { current ->
                        current.copy(
                            isSpecialCare = event.isSpecialCare ?: current.isSpecialCare,
                            isSpecialCareZone = event.isSpecialCareZone ?: current.isSpecialCareZone,
                            specialCareRingId = event.specialCareRingId ?: current.specialCareRingId,
                        )
                    }
                }
                bot.emitEvent(
                    BotEvent.FriendSpecialCareChange(
                        friendUin = friendUin,
                        friendUid = event.friendUid,
                        isSpecialCare = event.isSpecialCare,
                        isSpecialCareZone = event.isSpecialCareZone,
                        specialCareRingId = event.specialCareRingId,
                    ),
                )
            }

            is ProtocolEvent.FriendCategoriesChanged -> {
                val _ = enrichmentScope.launch {
                    try {
                        enrichFriendCategoriesChanged()
                    } catch (e: Exception) {
                        if (e is CancellationException) {
                            currentCoroutineContext().ensureActive()
                        }
                        logger.w(e) { "Failed to enrich FriendCategoriesChanged" }
                    }
                }
            }

            is ProtocolEvent.FriendDeleted -> {
                val friendUin = event.friendUin ?: resolveUinOrZero(event.friendUid)
                if (friendUin > 0L) {
                    bot.invalidateFriend(friendUin)
                } else {
                    bot.invalidateFriends()
                }
                bot.emitEvent(
                    BotEvent.FriendDelete(
                        friendUin = friendUin,
                        friendUid = event.friendUid,
                    ),
                )
            }

            is ProtocolEvent.PinChanged -> {
                bot.emitEvent(
                    BotEvent.PinChange(
                        peer = resolveFriendPeer(event.peer),
                        isPinned = event.isPinned,
                    ),
                )
            }

            is ProtocolEvent.GroupAdminChanged -> {
                val userUin = event.userUin ?: resolveUinOrZero(event.userUid)
                if (userUin > 0L) {
                    bot.getCachedGroup(event.groupUin)
                        ?.getCachedMember(userUin)
                        ?.updateInfo {
                            it.copy(role = if (event.isSet) GroupMemberRole.ADMIN else GroupMemberRole.MEMBER)
                        }
                }
                bot.emitEvent(
                    BotEvent.GroupAdminChange(
                        groupUin = event.groupUin,
                        userUin = userUin,
                        userUid = event.userUid,
                        isSet = event.isSet,
                    ),
                )
            }

            is ProtocolEvent.GroupEssenceMessageChanged -> {
                bot.emitEvent(
                    BotEvent.GroupEssenceMessageChange(
                        groupUin = event.groupUin,
                        sequence = event.sequence,
                        isSet = event.isSet,
                        operatorUin = event.operatorUin,
                        senderUin = event.senderUin,
                    ),
                )
            }

            is ProtocolEvent.GroupMemberIncreased -> {
                val userUin = event.userUin ?: resolveUinOrZero(event.userUid)
                val operatorUin = event.operatorUin ?: event.operatorUid?.let { bot.resolveUin(it) }
                val invitorUin = event.invitorUin ?: event.invitorUid?.let { bot.resolveUin(it) }

                val selfUin = bot.client.session.uin
                if (selfUin > 0L && userUin == selfUin) {
                    bot.invalidateGroups()
                } else {
                    bot.getCachedGroup(event.groupUin)?.let { group ->
                        group.updateInfo { it.copy(memberCount = it.memberCount + 1) }
                        group.invalidateMembers()
                    }
                }

                bot.emitEvent(
                    BotEvent.GroupMemberIncrease(
                        groupUin = event.groupUin,
                        userUin = userUin,
                        userUid = event.userUid,
                        operatorUin = operatorUin,
                        operatorUid = event.operatorUid,
                        invitorUin = invitorUin,
                        invitorUid = event.invitorUid,
                    ),
                )
            }

            is ProtocolEvent.GroupMemberDecreased -> {
                val userUin = event.userUin ?: resolveUinOrZero(event.userUid)
                val operatorUin = event.operatorUin ?: event.operatorUid?.let { bot.resolveUin(it) }

                val selfUin = bot.client.session.uin
                if (selfUin > 0L && userUin == selfUin) {
                    bot.invalidateGroup(event.groupUin)
                } else {
                    bot.getCachedGroup(event.groupUin)?.let { group ->
                        group.updateInfo { it.copy(memberCount = (it.memberCount - 1).coerceAtLeast(0)) }
                        if (userUin > 0L) {
                            group.invalidateMember(userUin)
                        } else {
                            group.invalidateMembers()
                        }
                    }
                }

                bot.emitEvent(
                    BotEvent.GroupMemberDecrease(
                        groupUin = event.groupUin,
                        userUin = userUin,
                        userUid = event.userUid,
                        operatorUin = operatorUin,
                        operatorUid = event.operatorUid,
                    ),
                )
            }

            is ProtocolEvent.GroupDisbanded -> {
                val operatorUin = event.operatorUin ?: resolveUinOrZero(event.operatorUid)
                bot.invalidateGroup(event.groupUin)
                bot.emitEvent(
                    BotEvent.GroupDisband(
                        groupUin = event.groupUin,
                        operatorUin = operatorUin,
                        operatorUid = event.operatorUid,
                    ),
                )
            }

            is ProtocolEvent.GroupNameChanged -> {
                val operatorUin = event.operatorUin ?: resolveUinOrZero(event.operatorUid)
                bot.getCachedGroup(event.groupUin)?.updateInfo { it.copy(name = event.name) }
                bot.emitEvent(
                    BotEvent.GroupNameChange(
                        groupUin = event.groupUin,
                        name = event.name,
                        operatorUin = operatorUin,
                        operatorUid = event.operatorUid,
                    ),
                )
            }

            is ProtocolEvent.GroupMuted -> {
                val userUin = event.userUin ?: resolveUinOrZero(event.userUid)
                val operatorUin = event.operatorUin ?: resolveUinOrZero(event.operatorUid)
                if (userUin > 0L) {
                    val mutedUntil = if (event.durationSeconds > 0) {
                        Clock.System.now().epochSeconds + event.durationSeconds
                    } else {
                        null
                    }
                    bot.getCachedGroup(event.groupUin)
                        ?.getCachedMember(userUin)
                        ?.updateInfo { it.copy(mutedUntil = mutedUntil) }
                }
                bot.emitEvent(
                    BotEvent.GroupMute(
                        groupUin = event.groupUin,
                        userUin = userUin,
                        userUid = event.userUid,
                        operatorUin = operatorUin,
                        operatorUid = event.operatorUid,
                        durationSeconds = event.durationSeconds,
                    ),
                )
            }

            is ProtocolEvent.GroupWholeMuted -> {
                val operatorUin = event.operatorUin ?: resolveUinOrZero(event.operatorUid)
                bot.getCachedGroup(event.groupUin)?.updateInfo { it.copy(isWholeMuted = event.isMute) }
                bot.emitEvent(
                    BotEvent.GroupWholeMute(
                        groupUin = event.groupUin,
                        operatorUin = operatorUin,
                        operatorUid = event.operatorUid,
                        isMute = event.isMute,
                    ),
                )
            }

            is ProtocolEvent.GroupNudge -> {
                bot.emitEvent(
                    BotEvent.GroupNudge(
                        groupUin = event.groupUin,
                        senderUin = event.senderUin,
                        receiverUin = event.receiverUin,
                        displayAction = event.displayAction,
                        displaySuffix = event.displaySuffix,
                        displayActionImgUrl = event.displayActionImgUrl,
                    ),
                )
            }

            is ProtocolEvent.GroupReactionChanged -> {
                val userUin = event.userUin ?: resolveUinOrZero(event.userUid)
                bot.emitEvent(
                    BotEvent.GroupMessageReaction(
                        groupUin = event.groupUin,
                        sequence = event.sequence,
                        userUin = userUin,
                        userUid = event.userUid,
                        code = event.code,
                        count = event.count,
                        isAdd = event.isAdd,
                        reactionType = event.reactionType,
                    ),
                )
            }

            is ProtocolEvent.GroupSpecialTitleGranted -> {
                bot.getCachedGroup(event.groupUin)
                    ?.getCachedMember(event.userUin)
                    ?.updateInfo { it.copy(specialTitle = event.specialTitle) }
                bot.emitEvent(
                    BotEvent.GroupSpecialTitleGrant(
                        groupUin = event.groupUin,
                        userUin = event.userUin,
                        specialTitle = event.specialTitle,
                    ),
                )
            }

            is ProtocolEvent.GroupMsgMaskChanged -> {
                val _ = enrichmentScope.launch {
                    try {
                        enrichGroupMsgMaskChanged(event)
                    } catch (e: Exception) {
                        if (e is CancellationException) {
                            currentCoroutineContext().ensureActive()
                        }
                        logger.w(e) { "Failed to enrich GroupMsgMaskChanged for group ${event.groupUin}" }
                    }
                }
            }

            is ProtocolEvent.GroupFileUploaded -> {
                val senderUin = event.senderUin.takeIf { it > 0L } ?: resolveUinOrZero(event.senderUid)
                bot.emitEvent(
                    BotEvent.GroupFileUpload(
                        groupUin = event.groupUin,
                        senderUin = senderUin,
                        senderUid = event.senderUid,
                        fileId = event.fileId,
                        fileName = event.fileName,
                        fileSize = event.fileSize,
                    ),
                )
            }

            is ProtocolEvent.GroupJoinRequestPush -> {
                val _ = enrichmentScope.launch {
                    try {
                        enrichGroupJoinRequest(event)
                    } catch (e: Exception) {
                        if (e is CancellationException) {
                            currentCoroutineContext().ensureActive()
                        }
                        logger.w(e) { "Failed to enrich GroupJoinRequestPush for group ${event.groupUin}" }
                    }
                }
            }

            is ProtocolEvent.GroupInvitedJoinRequestPush -> {
                val _ = enrichmentScope.launch {
                    try {
                        enrichGroupInvitedJoinRequest(event)
                    } catch (e: Exception) {
                        if (e is CancellationException) {
                            currentCoroutineContext().ensureActive()
                        }
                        logger.w(e) { "Failed to enrich GroupInvitedJoinRequestPush for group ${event.groupUin}" }
                    }
                }
            }

            is ProtocolEvent.GroupInvitationPush -> {
                val initiatorUin = event.invitorUin ?: resolveUinOrZero(event.invitorUid)
                bot.emitEvent(
                    BotEvent.GroupInvitation(
                        groupUin = event.groupUin,
                        invitationSeq = event.invitationSeq,
                        initiatorUin = initiatorUin,
                        initiatorUid = event.invitorUid,
                    ),
                )
            }
        }
    }

    private suspend fun enrichFriendCategoriesChanged() {
        bot.invalidateFriends()
        val categories = try {
            bot.client.contacts.fetchFriendCategories()
        } catch (e: Exception) {
            if (e is CancellationException) {
                currentCoroutineContext().ensureActive()
            }
            null
        }
        bot.emitEvent(
            BotEvent.FriendCategoriesChange(
                categories = categories,
            ),
        )
    }

    private suspend fun enrichGroupMsgMaskChanged(event: ProtocolEvent.GroupMsgMaskChanged) {
        val resolvedMask = event.msgMask ?: try {
            bot.getGroup(event.groupUin, forceUpdate = true)?.msgMask
        } catch (e: Exception) {
            if (e is CancellationException) {
                currentCoroutineContext().ensureActive()
            }
            null
        }
        if (resolvedMask != null) {
            bot.getCachedGroup(event.groupUin)?.updateInfo { it.copy(msgMask = resolvedMask) }
        }
        bot.emitEvent(
            BotEvent.GroupMsgMaskChange(
                groupUin = event.groupUin,
                msgMask = resolvedMask,
            ),
        )
    }

    private suspend fun enrichGroupJoinRequest(event: ProtocolEvent.GroupJoinRequestPush) {
        val initiatorUin = event.memberUin ?: resolveUinOrZero(event.memberUid)
        val matched = fetchRecentNotifications()
            .filterIsInstance<GroupNotification.JoinRequest>()
            .firstOrNull {
                it.groupUin == event.groupUin &&
                        it.state == RequestState.PENDING &&
                        (it.initiatorUid == event.memberUid || (initiatorUin > 0L && it.initiatorUin == initiatorUin))
            }

        bot.emitEvent(
            BotEvent.GroupJoinRequest(
                groupUin = event.groupUin,
                notificationSeq = matched?.notificationSeq ?: 0L,
                isFiltered = matched?.isFiltered ?: false,
                initiatorUin = matched?.initiatorUin?.takeIf { it > 0L } ?: initiatorUin,
                initiatorUid = event.memberUid,
                comment = matched?.comment?.ifEmpty { event.comment } ?: event.comment,
            ),
        )
    }

    private suspend fun enrichGroupInvitedJoinRequest(event: ProtocolEvent.GroupInvitedJoinRequestPush) {
        val invitorUin = event.invitorUin ?: resolveUinOrZero(event.invitorUid)
        val targetUin = event.targetUin ?: resolveUinOrZero(event.targetUid)
        val matched = fetchRecentNotifications()
            .filterIsInstance<GroupNotification.InvitedJoinRequest>()
            .firstOrNull {
                it.groupUin == event.groupUin &&
                        it.state == RequestState.PENDING &&
                        (it.initiatorUid == event.invitorUid || (invitorUin > 0L && it.initiatorUin == invitorUin)) &&
                        (it.targetUserUid == event.targetUid || (targetUin > 0L && it.targetUserUin == targetUin))
            }

        bot.emitEvent(
            BotEvent.GroupInvitedJoinRequest(
                groupUin = event.groupUin,
                notificationSeq = matched?.notificationSeq ?: 0L,
                invitorUin = matched?.initiatorUin?.takeIf { it > 0L } ?: invitorUin,
                invitorUid = event.invitorUid,
                targetUin = matched?.targetUserUin?.takeIf { it > 0L } ?: targetUin,
                targetUid = event.targetUid,
            ),
        )
    }

    private suspend fun fetchRecentNotifications(): List<GroupNotification> {
        val normal = try {
            bot.client.groups.fetchNotifications(isFiltered = false, count = 30).first
        } catch (e: Exception) {
            if (e is CancellationException) {
                currentCoroutineContext().ensureActive()
            }
            logger.w(e) { "Failed to fetch normal group notifications" }
            emptyList()
        }
        val filtered = try {
            bot.client.groups.fetchNotifications(isFiltered = true, count = 10).first
        } catch (e: Exception) {
            if (e is CancellationException) {
                currentCoroutineContext().ensureActive()
            }
            logger.w(e) { "Failed to fetch filtered group notifications" }
            emptyList()
        }
        return normal + filtered
    }

    private suspend fun resolveFriendPeer(peer: Peer): Peer = when (peer) {
        is Peer.Friend -> if (peer.uin == 0L && !peer.uid.isNullOrEmpty()) {
            peer.copy(uin = resolveUinOrZero(peer.uid.orEmpty()))
        } else {
            peer
        }

        else -> peer
    }

    private suspend fun resolveUinOrZero(uid: String): Long =
        if (uid.isEmpty()) 0L else (bot.resolveUin(uid) ?: 0L)
}
