package org.ntqqrev.acidify.bot.entity

import kotlinx.atomicfu.atomic
import org.ntqqrev.acidify.bot.Bot
import org.ntqqrev.acidify.bot.entity.internal.EntityCache
import org.ntqqrev.acidify.bot.message.OutgoingMessageBuilder
import org.ntqqrev.acidify.model.GroupAnnouncement
import org.ntqqrev.acidify.model.GroupInfo
import org.ntqqrev.acidify.model.GroupMemberRole
import org.ntqqrev.acidify.model.GroupMessageReactionUser
import org.ntqqrev.acidify.model.GroupMsgMask
import org.ntqqrev.acidify.model.Peer
import org.ntqqrev.acidify.model.file.GroupFileSystemList
import org.ntqqrev.acidify.model.message.EssenceMessageResult
import org.ntqqrev.acidify.model.message.HistoryMessages
import org.ntqqrev.acidify.model.message.ImageFormat
import org.ntqqrev.acidify.model.message.IncomingMessage
import org.ntqqrev.acidify.model.message.InlineKeyboardClickResult
import org.ntqqrev.acidify.model.message.OutgoingSegment
import org.ntqqrev.acidify.model.message.SendMessageOptions
import org.ntqqrev.acidify.model.message.SendMessageResult
import org.ntqqrev.acidify.model.message.VoiceTranscriptionRequestResult
import org.ntqqrev.acidify.spi.MediaSource

/**
 * Stateful group entity wrapping [GroupInfo] with a lazy member cache and convenience operations.
 */
public class BotGroup internal constructor(
    public val bot: Bot<*>,
    initialInfo: GroupInfo,
) {
    private val infoRef = atomic(initialInfo)

    internal val memberCache: EntityCache<Long, BotGroupMember> = EntityCache {
        fetchMembersInternal()
    }

    public val info: GroupInfo
        get() = infoRef.value

    public val uin: Long get() = info.uin
    public val name: String get() = info.name
    public val memberCount: Int get() = info.memberCount
    public val capacity: Int get() = info.capacity
    public val remark: String get() = info.remark
    public val createdAt: Long get() = info.createdAt
    public val description: String get() = info.description
    public val question: String get() = info.question
    public val announcementPreview: String get() = info.announcementPreview
    public val msgMask: GroupMsgMask get() = info.msgMask
    public val isWholeMuted: Boolean get() = info.isWholeMuted

    public fun asPeer(): Peer.Group = Peer.Group(uin = uin)

    public suspend fun getMembers(forceUpdate: Boolean = false): List<BotGroupMember> =
        memberCache.getAll(forceUpdate)

    public suspend fun getMember(memberUin: Long, forceUpdate: Boolean = false): BotGroupMember? =
        memberCache.get(memberUin, forceUpdate)

    public suspend fun getOwner(forceUpdate: Boolean = false): BotGroupMember? =
        getMembers(forceUpdate).firstOrNull { it.role == GroupMemberRole.OWNER }

    public suspend fun updateMemberCache() {
        memberCache.update()
    }

    public suspend fun sendMessage(
        options: SendMessageOptions = SendMessageOptions(),
        block: OutgoingMessageBuilder.() -> Unit,
    ): SendMessageResult {
        val segments = OutgoingMessageBuilder().apply(block).segments
        return sendMessage(segments, options)
    }

    public suspend fun sendMessage(
        segments: List<OutgoingSegment>,
        options: SendMessageOptions = SendMessageOptions(),
    ): SendMessageResult = bot.client.messages.send(asPeer(), segments, options)

    public suspend fun recallMessage(sequence: Long) {
        bot.client.messages.recall(asPeer(), sequence)
    }

    public suspend fun fetchHistory(
        limit: Int = 20,
        startSequence: Long? = null,
    ): HistoryMessages = bot.client.messages.fetchHistory(asPeer(), limit, startSequence)

    public suspend fun fetchMessage(sequence: Long): IncomingMessage? =
        bot.client.messages.fetchMessage(asPeer(), sequence)

    public suspend fun markRead(sequence: Long) {
        bot.client.messages.markRead(asPeer(), sequence)
    }

    public suspend fun requestVoiceTranscription(
        sequence: Long,
        requestId: Long? = null,
    ): VoiceTranscriptionRequestResult =
        bot.client.messages.requestVoiceTranscription(asPeer(), sequence, requestId)

    public suspend fun clickInlineKeyboardButton(
        botAppId: Long,
        messageSequence: Long,
        buttonId: String,
        callbackData: String = "",
    ): InlineKeyboardClickResult =
        bot.client.messages.clickInlineKeyboardButton(uin, botAppId, messageSequence, buttonId, callbackData)

    public suspend fun setName(name: String) {
        bot.client.groups.setName(uin, name)
        updateInfo { it.copy(name = name) }
    }

    public suspend fun setAvatar(source: MediaSource) {
        bot.client.groups.setAvatar(uin, source)
    }

    public suspend fun setAvatar(data: ByteArray) {
        bot.client.groups.setAvatar(uin, data)
    }

    public suspend fun fetchWholeMute(): Boolean =
        bot.client.groups.fetchWholeMute(uin).also { isMuted ->
            updateInfo { it.copy(isWholeMuted = isMuted) }
        }

    public suspend fun setWholeMute(isMute: Boolean) {
        bot.client.groups.setWholeMute(uin, isMute)
        updateInfo { it.copy(isWholeMuted = isMute) }
    }

    public suspend fun setMsgMask(mask: GroupMsgMask) {
        bot.client.groups.setMsgMask(uin, mask)
        updateInfo { it.copy(msgMask = mask) }
    }

    public suspend fun setPinned(isPinned: Boolean) {
        bot.client.contacts.setPinned(asPeer(), isPinned)
    }

    public suspend fun quit() {
        bot.client.groups.quit(uin)
        bot.invalidateGroup(uin)
    }

    public suspend fun sendNudge(targetUin: Long) {
        bot.client.groups.sendNudge(uin, targetUin)
    }

    public suspend fun setReaction(
        sequence: Long,
        code: String,
        type: Int = 1,
        isAdd: Boolean = true,
    ) {
        bot.client.groups.setReaction(uin, sequence, code, type, isAdd)
    }

    public suspend fun fetchReactionUsers(
        sequence: Long,
        code: String,
        type: Int = 1,
        count: Int = 50,
    ): List<GroupMessageReactionUser> =
        bot.client.groups.fetchReactionUsers(uin, sequence, code, type, count)

    public suspend fun setEssenceMessage(
        sequence: Long,
        isSet: Boolean,
        random: Int? = null,
    ) {
        bot.client.groups.setEssenceMessage(uin, sequence, isSet, random)
    }

    public suspend fun fetchEssenceMessages(
        pageIndex: Int = 0,
        pageSize: Int = 20,
    ): EssenceMessageResult =
        bot.client.groups.fetchEssenceMessages(uin, pageIndex, pageSize)

    public suspend fun fetchAnnouncements(): List<GroupAnnouncement> =
        bot.client.groups.fetchAnnouncements(uin)

    public suspend fun sendAnnouncement(
        content: String,
        image: MediaSource? = null,
        imageFormat: ImageFormat? = null,
        showEditCard: Boolean = false,
        showTipWindow: Boolean = true,
        confirmRequired: Boolean = true,
        isPinned: Boolean = false,
    ): String = bot.client.groups.sendAnnouncement(
        groupUin = uin,
        content = content,
        image = image,
        imageFormat = imageFormat,
        showEditCard = showEditCard,
        showTipWindow = showTipWindow,
        confirmRequired = confirmRequired,
        isPinned = isPinned,
    )

    public suspend fun sendAnnouncement(
        content: String,
        imageData: ByteArray,
        imageFormat: ImageFormat? = null,
        showEditCard: Boolean = false,
        showTipWindow: Boolean = true,
        confirmRequired: Boolean = true,
        isPinned: Boolean = false,
    ): String = bot.client.groups.sendAnnouncement(
        groupUin = uin,
        content = content,
        imageData = imageData,
        imageFormat = imageFormat,
        showEditCard = showEditCard,
        showTipWindow = showTipWindow,
        confirmRequired = confirmRequired,
        isPinned = isPinned,
    )

    public suspend fun deleteAnnouncement(announcementId: String) {
        bot.client.groups.deleteAnnouncement(uin, announcementId)
    }

    public suspend fun setJoinRequest(
        notificationSeq: Long,
        isFiltered: Boolean = false,
        accept: Boolean = true,
        reason: String = "",
        eventType: Int = 1,
    ) {
        bot.setGroupJoinRequest(
            groupUin = uin,
            notificationSeq = notificationSeq,
            isFiltered = isFiltered,
            accept = accept,
            reason = reason,
            eventType = eventType,
        )
    }

    public suspend fun setGroupRequest(
        sequence: Long,
        eventType: Int,
        accept: Boolean,
        isFiltered: Boolean = false,
        reason: String = "",
    ) {
        bot.setGroupRequest(
            groupUin = uin,
            sequence = sequence,
            eventType = eventType,
            accept = accept,
            isFiltered = isFiltered,
            reason = reason,
        )
    }

    public suspend fun listFiles(
        parentFolderId: String = "/",
        startIndex: Int = 0,
        limit: Int = 100,
    ): GroupFileSystemList =
        bot.client.files.listGroupFiles(uin, parentFolderId, startIndex, limit)

    public suspend fun uploadFile(
        fileName: String,
        source: MediaSource,
        parentFolderId: String = "/",
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): String =
        bot.client.files.uploadGroupFile(uin, fileName, source, parentFolderId, onProgress)

    public suspend fun uploadFile(
        fileName: String,
        data: ByteArray,
        parentFolderId: String = "/",
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): String =
        bot.client.files.uploadGroupFile(uin, fileName, data, parentFolderId, onProgress)

    public suspend fun getFileDownloadUrl(fileId: String): String =
        bot.client.files.getGroupFileDownloadUrl(uin, fileId)

    public suspend fun moveFile(
        fileId: String,
        parentFolderId: String,
        targetFolderId: String,
    ) {
        bot.client.files.moveGroupFile(uin, fileId, parentFolderId, targetFolderId)
    }

    public suspend fun renameFile(
        fileId: String,
        parentFolderId: String,
        newFileName: String,
    ) {
        bot.client.files.renameGroupFile(uin, fileId, parentFolderId, newFileName)
    }

    public suspend fun deleteFile(fileId: String) {
        bot.client.files.deleteGroupFile(uin, fileId)
    }

    public suspend fun persistFile(fileId: String) {
        bot.client.files.persistGroupFile(uin, fileId)
    }

    public suspend fun createFolder(folderName: String): String =
        bot.client.files.createGroupFolder(uin, folderName)

    public suspend fun renameFolder(folderId: String, newFolderName: String) {
        bot.client.files.renameGroupFolder(uin, folderId, newFolderName)
    }

    public suspend fun deleteFolder(folderId: String) {
        bot.client.files.deleteGroupFolder(uin, folderId)
    }

    internal fun getCachedMember(memberUin: Long): BotGroupMember? =
        memberCache.getCached(memberUin)

    internal suspend fun invalidateMembers() {
        memberCache.invalidate()
    }

    internal suspend fun invalidateMember(memberUin: Long) {
        memberCache.invalidateKey(memberUin)
    }

    internal fun updateInfo(transform: (GroupInfo) -> GroupInfo) {
        while (true) {
            val current = infoRef.value
            val next = transform(current)
            if (infoRef.compareAndSet(current, next)) return
        }
    }

    private suspend fun fetchMembersInternal(): Map<Long, BotGroupMember> =
        bot.client.groups.fetchMembers(info.uin).associate { memberInfo ->
            val existing = memberCache.getCached(memberInfo.uin)
            val entity = if (existing != null) {
                existing.updateInfo { memberInfo }
                existing
            } else {
                BotGroupMember(bot, this, memberInfo)
            }
            memberInfo.uin to entity
        }

    override fun toString(): String = "$name ($uin)"
}
