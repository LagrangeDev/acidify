package org.ntqqrev.acidify.js

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.*
import org.ntqqrev.acidify.common.MediaSource
import org.ntqqrev.acidify.common.UnsafeAcidifyApi
import org.ntqqrev.acidify.event.*
import org.ntqqrev.acidify.message.*
import org.ntqqrev.acidify.struct.*
import org.ntqqrev.acidify.struct.sync.*
import kotlin.js.Promise
import kotlin.reflect.KClass

@JsExport
@JsName("AbstractBot")
@AcidifyJsWrapper
abstract class JsAbstractBot internal constructor(
    protected open val bot: AbstractBot
) : CoroutineScope by bot {
    // Keyed by event type as well, so one callback can listen to several event types.
    private val jobMap = mutableMapOf<Pair<KClass<*>, dynamic>, Job>()

    val uin: Long get() = bot.uin
    val uid: String get() = bot.uid
    val isLoggedIn: Boolean get() = bot.isLoggedIn
    val faceDetailMap: Map<String, BotFaceDetail> get() = bot.faceDetailMap

    private inline fun <reified T : AcidifyEvent> subscribeTracking(noinline callback: (T) -> Unit): ((T) -> Unit) {
        val key = T::class to callback
        // Subscribing the same callback twice is a no-op, like EventTarget.addEventListener.
        if (jobMap[key]?.isActive == true) return callback
        val job = launch {
            bot.eventFlow.filterIsInstance<T>().collect { callback(it) }
        }
        jobMap[key] = job
        job.invokeOnCompletion {
            if (jobMap[key] === job) jobMap.remove(key)
        }
        return callback
    }

    private inline fun <reified T : AcidifyEvent> tryUnsubscribe(noinline callback: (T) -> Unit): Boolean {
        val job = jobMap.remove(T::class to callback) ?: return false
        job.cancel()
        return true
    }

    @UnsafeAcidifyApi
    fun unsafeSendPacket(cmd: String, payload: ByteArray, timeoutMillis: Long = 10000L) = promise {
        bot.sendPacket(cmd, payload, timeoutMillis)
    }

    fun online(preloadContacts: Boolean = false) = promise { bot.online(preloadContacts) }

    fun offline() = promise { bot.offline() }

    fun fetchUserInfoByUin(uin: Long): Promise<BotUserInfo> = promise { bot.fetchUserInfoByUin(uin) }

    fun fetchUserInfoByUid(uid: String): Promise<BotUserInfo> = promise { bot.fetchUserInfoByUid(uid) }

    fun fetchFriends(): Promise<Array<BotFriendData>> = promise { bot.fetchFriends().toTypedArray() }

    fun fetchGroups(): Promise<Array<BotGroupData>> = promise { bot.fetchGroups().toTypedArray() }

    fun fetchGroupMembers(groupUin: Long): Promise<Array<BotGroupMemberData>> = promise {
        bot.fetchGroupMembers(groupUin).toTypedArray()
    }

    fun getFriends(forceUpdate: Boolean = false): Promise<Array<org.ntqqrev.acidify.entity.BotFriend>> = promise {
        bot.getFriends(forceUpdate).toTypedArray()
    }

    fun getFriend(uin: Long, forceUpdate: Boolean = false): Promise<org.ntqqrev.acidify.entity.BotFriend?> = promise {
        bot.getFriend(uin, forceUpdate)
    }

    fun getGroups(forceUpdate: Boolean = false): Promise<Array<org.ntqqrev.acidify.entity.BotGroup>> = promise {
        bot.getGroups(forceUpdate).toTypedArray()
    }

    fun getGroup(uin: Long, forceUpdate: Boolean = false): Promise<org.ntqqrev.acidify.entity.BotGroup?> = promise {
        bot.getGroup(uin, forceUpdate)
    }

    fun getGroupMembers(
        groupUin: Long,
        forceUpdate: Boolean = false
    ): Promise<Array<org.ntqqrev.acidify.entity.BotGroupMember>?> = promise {
        bot.getGroupMembers(groupUin, forceUpdate)?.toTypedArray()
    }

    fun getGroupMember(
        groupUin: Long,
        memberUin: Long,
        forceUpdate: Boolean = false
    ): Promise<org.ntqqrev.acidify.entity.BotGroupMember?> = promise {
        bot.getGroupMember(groupUin, memberUin, forceUpdate)
    }

    fun getUinByUid(uid: String): Promise<Long> = promise { bot.getUinByUid(uid) }

    fun getUidByUin(uin: Long, mayComeFromGroupUin: Long? = null): Promise<String> = promise {
        bot.getUidByUin(uin, mayComeFromGroupUin)
    }

    fun refreshFaceDetailsMap() = promise { bot.refreshFaceDetailsMap() }

    fun getFaceDetail(faceId: String): Promise<BotFaceDetail?> = promise { bot.getFaceDetail(faceId) }

    fun getCustomFaces(): Promise<Array<BotCustomFace>> = promise { bot.getCustomFaces().toTypedArray() }

    fun getCustomFaceUrl(): Promise<Array<String>> = promise {
        bot.getCustomFaces().map { it.url }.toTypedArray()
    }

    fun getMarketFacePackages(): Promise<Array<BotMarketFacePackage>> = promise {
        bot.getMarketFacePackages().toTypedArray()
    }

    fun getMarketFaceKeys(emojiPackageId: Int, emojiIds: Array<String>): Promise<Map<String, String>> = promise {
        bot.getMarketFaceKeys(emojiPackageId, emojiIds.toList())
    }

    fun getMarketFaces(emojiPackageId: Int, fetchKeys: Boolean = true): Promise<Array<BotMarketFace>> = promise {
        bot.getMarketFaces(emojiPackageId, fetchKeys).toTypedArray()
    }

    fun getPins(): Promise<BotPinnedChats> = promise { bot.getPins() }

    fun syncInfo(
        cursor: BotSyncCursor = BotSyncCursor(),
        includePinned: Boolean = true,
        includeOnlineDevices: Boolean = true,
        timeoutMillis: Long = 15_000L,
    ): Promise<BotInfoSyncResult> = promise {
        bot.syncInfo(
            cursor = cursor,
            includePinned = includePinned,
            includeOnlineDevices = includeOnlineDevices,
            timeoutMillis = timeoutMillis,
        )
    }

    fun batchSyncGroupMessages(
        ranges: Array<BotGroupSyncRange>,
        timeoutMillis: Long = 15_000L,
    ): Promise<Array<BotSyncGroupMessages>> = promise {
        bot.batchSyncGroupMessages(ranges.toList(), timeoutMillis).toTypedArray()
    }

    fun batchSyncFriendMessages(
        ranges: Array<BotFriendSyncRange>,
        timeoutMillis: Long = 15_000L,
    ): Promise<Array<BotSyncFriendMessages>> = promise {
        bot.batchSyncFriendMessages(ranges.toList(), timeoutMillis).toTypedArray()
    }

    fun setFriendPin(friendUin: Long, isPinned: Boolean) = promise {
        bot.setFriendPin(friendUin, isPinned)
    }

    fun setGroupPin(groupUin: Long, isPinned: Boolean) = promise {
        bot.setGroupPin(groupUin, isPinned)
    }

    fun setAvatar(imageData: ByteArray) = promise { bot.setAvatar(imageData) }

    fun setAvatarFromSource(imageSource: MediaSource) = promise { bot.setAvatar(imageSource) }

    fun setNickname(nickname: String) = promise { bot.setNickname(nickname) }

    fun setBio(bio: String) = promise { bot.setBio(bio) }

    fun getSKey(): Promise<String> = promise { bot.getSKey() }

    fun getPSKey(domain: String): Promise<String> = promise { bot.getPSKey(domain) }

    fun getCookies(domain: String): Promise<Map<String, String>> = promise { bot.getCookies(domain) }

    fun getCsrfToken(): Promise<Int> = promise { bot.getCsrfToken() }

    fun sendFriendMessage(
        friendUin: Long,
        build: (JsBotOutgoingMessageBuilder) -> Unit
    ): Promise<BotOutgoingMessageResult> = promise {
        bot.sendFriendMessage(friendUin) {
            val b = JsBotOutgoingMessageBuilder(this)
            build(b)
        }
    }

    fun sendFriendMessageRich(
        friendUin: Long,
        clientSequence: Long,
        random: Int,
        build: (JsBotOutgoingMessageBuilder) -> Unit
    ): Promise<BotOutgoingMessageResult> = promise {
        bot.sendFriendMessage(friendUin, clientSequence, random) {
            val b = JsBotOutgoingMessageBuilder(this)
            build(b)
        }
    }

    fun sendFriendMessageBySegments(
        friendUin: Long,
        clientSequence: Long,
        random: Int,
        segments: Array<BotOutgoingSegment>
    ): Promise<BotOutgoingMessageResult> = promise {
        bot.sendFriendMessage(friendUin, clientSequence, random, segments.toList())
    }

    fun sendGroupMessage(
        groupUin: Long,
        build: (JsBotOutgoingMessageBuilder) -> Unit
    ): Promise<BotOutgoingMessageResult> = promise {
        bot.sendGroupMessage(groupUin) {
            val b = JsBotOutgoingMessageBuilder(this)
            build(b)
        }
    }

    fun sendGroupMessageRich(
        groupUin: Long,
        clientSequence: Long,
        random: Int,
        build: (JsBotOutgoingMessageBuilder) -> Unit
    ): Promise<BotOutgoingMessageResult> = promise {
        bot.sendGroupMessage(groupUin, clientSequence, random) {
            val b = JsBotOutgoingMessageBuilder(this)
            build(b)
        }
    }

    fun sendGroupMessageBySegments(
        groupUin: Long,
        clientSequence: Long,
        random: Int,
        segments: Array<BotOutgoingSegment>
    ): Promise<BotOutgoingMessageResult> = promise {
        bot.sendGroupMessage(groupUin, clientSequence, random, segments.toList())
    }

    fun recallFriendMessage(friendUin: Long, sequence: Long) = promise {
        bot.recallFriendMessage(friendUin, sequence)
    }

    fun recallGroupMessage(groupUin: Long, sequence: Long) = promise {
        bot.recallGroupMessage(groupUin, sequence)
    }

    fun getFriendHistoryMessages(
        friendUin: Long,
        limit: Int,
        startSequence: Long? = null
    ): Promise<BotHistoryMessages> = promise {
        bot.getFriendHistoryMessages(friendUin, limit, startSequence)
    }

    fun getGroupHistoryMessages(
        groupUin: Long,
        limit: Int,
        startSequence: Long? = null
    ): Promise<BotHistoryMessages> = promise {
        bot.getGroupHistoryMessages(groupUin, limit, startSequence)
    }

    fun getDownloadUrl(resourceId: String): Promise<String> = promise {
        bot.getDownloadUrl(resourceId)
    }

    fun getVideoThumbnailDownloadUrl(resourceId: String): Promise<String> = promise {
        bot.getVideoThumbnailDownloadUrl(resourceId)
    }

    fun getForwardedMessages(resId: String): Promise<Array<BotForwardedMessage>> = promise {
        bot.getForwardedMessages(resId).toTypedArray()
    }

    fun markFriendMessagesAsRead(friendUin: Long, startSequence: Long, startTime: Long) = promise {
        bot.markFriendMessagesAsRead(friendUin, startSequence, startTime)
    }

    fun markGroupMessagesAsRead(groupUin: Long, startSequence: Long) = promise {
        bot.markGroupMessagesAsRead(groupUin, startSequence)
    }

    fun clickFriendInlineKeyboardButton(
        sequence: Long,
        botAppId: Long,
        buttonId: String,
        callbackData: String,
    ): Promise<BotInlineKeyboardClickResult> = promise {
        bot.clickFriendInlineKeyboardButton(sequence, botAppId, buttonId, callbackData)
    }

    fun clickGroupInlineKeyboardButton(
        groupUin: Long,
        sequence: Long,
        botAppId: Long,
        buttonId: String,
        callbackData: String,
    ): Promise<BotInlineKeyboardClickResult> = promise {
        bot.clickGroupInlineKeyboardButton(groupUin, sequence, botAppId, buttonId, callbackData)
    }

    fun sendFriendNudge(friendUin: Long, isSelf: Boolean = false) = promise {
        bot.sendFriendNudge(friendUin, isSelf)
    }

    fun sendProfileLike(friendUin: Long, count: Int = 1) = promise {
        bot.sendProfileLike(friendUin, count)
    }

    fun setFriendRemark(friendUin: Long, remark: String) = promise {
        bot.setFriendRemark(friendUin, remark)
    }

    fun setFriendCategory(friendUin: Long, categoryId: Int) = promise {
        bot.setFriendCategory(friendUin, categoryId)
    }

    fun deleteFriend(friendUin: Long, block: Boolean = false) = promise {
        bot.deleteFriend(friendUin, block)
    }

    fun getFriendRequests(isFiltered: Boolean = false, limit: Int = 20): Promise<Array<BotFriendRequest>> = promise {
        bot.getFriendRequests(isFiltered, limit).toTypedArray()
    }

    fun setFriendRequest(initiatorUid: String, accept: Boolean, isFiltered: Boolean = false) = promise {
        bot.setFriendRequest(initiatorUid, accept, isFiltered)
    }

    fun setGroupName(groupUin: Long, groupName: String) = promise {
        bot.setGroupName(groupUin, groupName)
    }

    fun setGroupAvatar(groupUin: Long, imageData: ByteArray) = promise {
        bot.setGroupAvatar(groupUin, imageData)
    }

    fun setGroupAvatarFromSource(groupUin: Long, imageSource: MediaSource) = promise {
        bot.setGroupAvatar(groupUin, imageSource)
    }

    fun setGroupMsgMask(groupUin: Long, msgMask: GroupMsgMask) = promise {
        bot.setGroupMsgMask(groupUin, msgMask)
    }

    fun setGroupMemberCard(groupUin: Long, memberUin: Long, card: String) = promise {
        bot.setGroupMemberCard(groupUin, memberUin, card)
    }

    fun setGroupMemberSpecialTitle(groupUin: Long, memberUin: Long, specialTitle: String) = promise {
        bot.setGroupMemberSpecialTitle(groupUin, memberUin, specialTitle)
    }

    fun setGroupMemberAdmin(groupUin: Long, memberUin: Long, isAdmin: Boolean) = promise {
        bot.setGroupMemberAdmin(groupUin, memberUin, isAdmin)
    }

    fun setGroupMemberMute(groupUin: Long, memberUin: Long, duration: Int) = promise {
        bot.setGroupMemberMute(groupUin, memberUin, duration)
    }

    fun setGroupWholeMute(groupUin: Long, isMute: Boolean) = promise {
        bot.setGroupWholeMute(groupUin, isMute)
    }

    fun kickGroupMember(groupUin: Long, memberUin: Long, rejectAddRequest: Boolean = false, reason: String = "") =
        promise {
            bot.kickGroupMember(groupUin, memberUin, rejectAddRequest, reason)
        }

    fun getGroupAnnouncements(groupUin: Long): Promise<Array<BotGroupAnnouncement>> = promise {
        bot.getGroupAnnouncements(groupUin).toTypedArray()
    }

    fun sendGroupAnnouncement(
        groupUin: Long,
        content: String,
        imageData: ByteArray? = null,
        imageFormat: ImageFormat? = null,
        showEditCard: Boolean = false,
        showTipWindow: Boolean = true,
        confirmRequired: Boolean = true,
        isPinned: Boolean = false,
    ): Promise<String> = promise {
        bot.sendGroupAnnouncement(
            groupUin,
            content,
            imageData,
            imageFormat,
            showEditCard,
            showTipWindow,
            confirmRequired,
            isPinned
        )
    }

    fun sendGroupAnnouncementFromSource(
        groupUin: Long,
        content: String,
        imageSource: MediaSource? = null,
        imageFormat: ImageFormat? = null,
        showEditCard: Boolean = false,
        showTipWindow: Boolean = true,
        confirmRequired: Boolean = true,
        isPinned: Boolean = false,
    ): Promise<String> = promise {
        bot.sendGroupAnnouncement(
            groupUin,
            content,
            imageSource,
            imageFormat,
            showEditCard,
            showTipWindow,
            confirmRequired,
            isPinned
        )
    }

    fun deleteGroupAnnouncement(groupUin: Long, announcementId: String) = promise {
        bot.deleteGroupAnnouncement(groupUin, announcementId)
    }

    fun getGroupEssenceMessages(
        groupUin: Long,
        pageIndex: Int,
        pageSize: Int
    ): Promise<BotEssenceMessageResult> = promise {
        bot.getGroupEssenceMessages(groupUin, pageIndex, pageSize)
    }

    fun setGroupEssenceMessage(groupUin: Long, sequence: Long, isSet: Boolean) = promise {
        bot.setGroupEssenceMessage(groupUin, sequence, isSet)
    }

    fun quitGroup(groupUin: Long) = promise { bot.quitGroup(groupUin) }

    fun getGroupMessageReactionUsers(
        groupUin: Long,
        sequence: Long,
        code: String,
        type: Int = 1,
    ): Promise<Array<BotGroupMessageReactionUser>> = promise {
        bot.getGroupMessageReactionUsers(groupUin, sequence, code, type).toTypedArray()
    }

    fun setGroupMessageReaction(
        groupUin: Long,
        sequence: Long,
        code: String,
        type: Int = 1,
        isAdd: Boolean = true
    ) = promise {
        bot.setGroupMessageReaction(groupUin, sequence, code, type, isAdd)
    }

    fun sendGroupNudge(groupUin: Long, targetUin: Long) = promise {
        bot.sendGroupNudge(groupUin, targetUin)
    }

    fun getGroupNotifications(
        startSequence: Long? = null,
        isFiltered: Boolean = false,
        count: Int = 20
    ): Promise<JsGroupNotifications> = promise {
        val (list, next) = bot.getGroupNotifications(startSequence, isFiltered, count)
        JsGroupNotifications(list.toTypedArray(), next)
    }

    fun setGroupRequest(
        groupUin: Long,
        sequence: Long,
        eventType: Int,
        accept: Boolean,
        isFiltered: Boolean = false,
        reason: String = ""
    ) = promise {
        bot.setGroupRequest(groupUin, sequence, eventType, accept, isFiltered, reason)
    }

    fun setGroupInvitation(groupUin: Long, invitationSeq: Long, accept: Boolean) = promise {
        bot.setGroupInvitation(groupUin, invitationSeq, accept)
    }

    fun uploadGroupFile(
        groupUin: Long,
        fileName: String,
        fileData: ByteArray,
        parentFolderId: String = "/",
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): Promise<String> = promise {
        bot.uploadGroupFile(groupUin, fileName, fileData, parentFolderId, onProgress)
    }

    fun uploadGroupFileFromSource(
        groupUin: Long,
        fileName: String,
        fileSource: MediaSource,
        parentFolderId: String = "/",
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): Promise<String> = promise {
        bot.uploadGroupFile(groupUin, fileName, fileSource, parentFolderId, onProgress)
    }

    fun uploadPrivateFile(
        friendUin: Long,
        fileName: String,
        fileData: ByteArray,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): Promise<String> = promise {
        bot.uploadPrivateFile(friendUin, fileName, fileData, onProgress)
    }

    fun uploadPrivateFileFromSource(
        friendUin: Long,
        fileName: String,
        fileSource: MediaSource,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): Promise<String> = promise {
        bot.uploadPrivateFile(friendUin, fileName, fileSource, onProgress)
    }

    fun getPrivateFileDownloadUrl(
        friendUin: Long,
        fileId: String,
        fileHash: String,
        isSelfSend: Boolean = false
    ): Promise<String> = promise {
        bot.getPrivateFileDownloadUrl(friendUin, fileId, fileHash, isSelfSend)
    }

    fun getGroupFileDownloadUrl(groupUin: Long, fileId: String): Promise<String> = promise {
        bot.getGroupFileDownloadUrl(groupUin, fileId)
    }

    fun getGroupFileList(
        groupUin: Long,
        targetDirectory: String = "/",
        startIndex: Int = 0,
        limit: Int = 100
    ): Promise<BotGroupFileSystemList> = promise {
        bot.getGroupFileList(groupUin, targetDirectory, startIndex, limit)
    }

    fun renameGroupFile(groupUin: Long, fileId: String, parentFolderId: String, newFileName: String) = promise {
        bot.renameGroupFile(groupUin, fileId, parentFolderId, newFileName)
    }

    fun moveGroupFile(groupUin: Long, fileId: String, parentFolderId: String, targetFolderId: String) = promise {
        bot.moveGroupFile(groupUin, fileId, parentFolderId, targetFolderId)
    }

    fun deleteGroupFile(groupUin: Long, fileId: String) = promise {
        bot.deleteGroupFile(groupUin, fileId)
    }

    fun persistGroupFile(groupUin: Long, fileId: String) = promise {
        bot.persistGroupFile(groupUin, fileId)
    }

    fun createGroupFolder(groupUin: Long, folderName: String): Promise<String> = promise {
        bot.createGroupFolder(groupUin, folderName)
    }

    fun renameGroupFolder(groupUin: Long, folderId: String, newFolderName: String) = promise {
        bot.renameGroupFolder(groupUin, folderId, newFolderName)
    }

    fun deleteGroupFolder(groupUin: Long, folderId: String) = promise {
        bot.deleteGroupFolder(groupUin, folderId)
    }

    fun onAndroidSessionStoreUpdated(callback: (AndroidSessionStoreUpdatedEvent) -> Unit) = subscribeTracking(callback)
    fun offAndroidSessionStoreUpdated(callback: (AndroidSessionStoreUpdatedEvent) -> Unit) = tryUnsubscribe(callback)

    fun onBotOffline(callback: (BotOfflineEvent) -> Unit) = subscribeTracking(callback)
    fun offBotOffline(callback: (BotOfflineEvent) -> Unit) = tryUnsubscribe(callback)

    fun onFriendDoNotDisturbChange(callback: (FriendDoNotDisturbChangeEvent) -> Unit) = subscribeTracking(callback)
    fun offFriendDoNotDisturbChange(callback: (FriendDoNotDisturbChangeEvent) -> Unit) = tryUnsubscribe(callback)

    fun onFriendFileUpload(callback: (FriendFileUploadEvent) -> Unit) = subscribeTracking(callback)
    fun offFriendFileUpload(callback: (FriendFileUploadEvent) -> Unit) = tryUnsubscribe(callback)

    fun onFriendMessageRead(callback: (FriendMessageReadEvent) -> Unit) = subscribeTracking(callback)
    fun offFriendMessageRead(callback: (FriendMessageReadEvent) -> Unit) = tryUnsubscribe(callback)

    fun onFriendNudge(callback: (FriendNudgeEvent) -> Unit) = subscribeTracking(callback)
    fun offFriendNudge(callback: (FriendNudgeEvent) -> Unit) = tryUnsubscribe(callback)

    fun onFriendRequest(callback: (FriendRequestEvent) -> Unit) = subscribeTracking(callback)
    fun offFriendRequest(callback: (FriendRequestEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupAdminChange(callback: (GroupAdminChangeEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupAdminChange(callback: (GroupAdminChangeEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupEssenceMessageChange(callback: (GroupEssenceMessageChangeEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupEssenceMessageChange(callback: (GroupEssenceMessageChangeEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupFileUpload(callback: (GroupFileUploadEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupFileUpload(callback: (GroupFileUploadEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupInvitation(callback: (GroupInvitationEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupInvitation(callback: (GroupInvitationEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupInvitedJoinRequest(callback: (GroupInvitedJoinRequestEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupInvitedJoinRequest(callback: (GroupInvitedJoinRequestEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupJoinRequest(callback: (GroupJoinRequestEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupJoinRequest(callback: (GroupJoinRequestEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupMemberDecrease(callback: (GroupMemberDecreaseEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupMemberDecrease(callback: (GroupMemberDecreaseEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupMemberIncrease(callback: (GroupMemberIncreaseEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupMemberIncrease(callback: (GroupMemberIncreaseEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupMessageReaction(callback: (GroupMessageReactionEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupMessageReaction(callback: (GroupMessageReactionEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupMessageRead(callback: (GroupMessageReadEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupMessageRead(callback: (GroupMessageReadEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupMsgMaskChange(callback: (GroupMsgMaskChangeEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupMsgMaskChange(callback: (GroupMsgMaskChangeEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupMute(callback: (GroupMuteEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupMute(callback: (GroupMuteEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupNameChange(callback: (GroupNameChangeEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupNameChange(callback: (GroupNameChangeEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupNudge(callback: (GroupNudgeEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupNudge(callback: (GroupNudgeEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupSpecialTitleGrant(callback: (GroupSpecialTitleGrantEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupSpecialTitleGrant(callback: (GroupSpecialTitleGrantEvent) -> Unit) = tryUnsubscribe(callback)

    fun onGroupWholeMute(callback: (GroupWholeMuteEvent) -> Unit) = subscribeTracking(callback)
    fun offGroupWholeMute(callback: (GroupWholeMuteEvent) -> Unit) = tryUnsubscribe(callback)

    fun onPinChanged(callback: (PinChangedEvent) -> Unit) = subscribeTracking(callback)
    fun offPinChanged(callback: (PinChangedEvent) -> Unit) = tryUnsubscribe(callback)

    fun onMessageReceive(callback: (MessageReceiveEvent) -> Unit) = subscribeTracking(callback)
    fun offMessageReceive(callback: (MessageReceiveEvent) -> Unit) = tryUnsubscribe(callback)

    fun onMessageRecall(callback: (MessageRecallEvent) -> Unit) = subscribeTracking(callback)
    fun offMessageRecall(callback: (MessageRecallEvent) -> Unit) = tryUnsubscribe(callback)

    fun onQRCodeGenerated(callback: (QRCodeGeneratedEvent) -> Unit) = subscribeTracking(callback)
    fun offQRCodeGenerated(callback: (QRCodeGeneratedEvent) -> Unit) = tryUnsubscribe(callback)

    fun onQRCodeStateQuery(callback: (QRCodeStateQueryEvent) -> Unit) = subscribeTracking(callback)
    fun offQRCodeStateQuery(callback: (QRCodeStateQueryEvent) -> Unit) = tryUnsubscribe(callback)

    fun onSessionStoreUpdated(callback: (SessionStoreUpdatedEvent) -> Unit) = subscribeTracking(callback)
    fun offSessionStoreUpdated(callback: (SessionStoreUpdatedEvent) -> Unit) = tryUnsubscribe(callback)
}
