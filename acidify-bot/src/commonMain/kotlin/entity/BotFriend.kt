package org.ntqqrev.acidify.bot.entity

import kotlinx.atomicfu.atomic
import org.ntqqrev.acidify.bot.Bot
import org.ntqqrev.acidify.bot.message.OutgoingMessageBuilder
import org.ntqqrev.acidify.model.FriendInfo
import org.ntqqrev.acidify.model.Peer
import org.ntqqrev.acidify.model.UserGender
import org.ntqqrev.acidify.model.UserInfo
import org.ntqqrev.acidify.model.message.HistoryMessages
import org.ntqqrev.acidify.model.message.IncomingMessage
import org.ntqqrev.acidify.model.message.InlineKeyboardClickResult
import org.ntqqrev.acidify.model.message.MessageRecallReceipt
import org.ntqqrev.acidify.model.message.OutgoingSegment
import org.ntqqrev.acidify.model.message.SendMessageOptions
import org.ntqqrev.acidify.model.message.SendMessageResult
import org.ntqqrev.acidify.model.message.VoiceTranscriptionRequestResult
import org.ntqqrev.acidify.spi.MediaSource

/**
 * Stateful friend entity wrapping [FriendInfo] with convenience operations.
 */
public class BotFriend internal constructor(
    public val bot: Bot<*>,
    initialInfo: FriendInfo,
) {
    private val infoRef = atomic(initialInfo)

    public val info: FriendInfo
        get() = infoRef.value

    public val uin: Long get() = info.uin
    public val uid: String get() = info.uid
    public val nickname: String get() = info.nickname
    public val remark: String get() = info.remark
    public val bio: String get() = info.bio
    public val qid: String get() = info.qid
    public val age: Int get() = info.age
    public val gender: UserGender get() = info.gender
    public val categoryId: Int get() = info.categoryId
    public val categoryName: String get() = info.categoryName
    public val isDoNotDisturb: Boolean get() = info.isDoNotDisturb
    public val isSpecialCare: Boolean get() = info.isSpecialCare
    public val isSpecialCareZone: Boolean get() = info.isSpecialCareZone
    public val specialCareRingId: String get() = info.specialCareRingId

    public fun asPeer(): Peer.Friend = Peer.Friend(uin = uin, uid = uid)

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

    public suspend fun recallMessage(
        sequence: Long,
        receipt: MessageRecallReceipt? = null,
    ) {
        bot.client.messages.recall(asPeer(), sequence, receipt)
    }

    public suspend fun fetchHistory(
        limit: Int = 20,
        startSequence: Long? = null,
    ): HistoryMessages = bot.client.messages.fetchHistory(asPeer(), limit, startSequence)

    public suspend fun fetchMessage(sequence: Long): IncomingMessage? =
        bot.client.messages.fetchMessage(asPeer(), sequence)

    public suspend fun fetchLatestSequence(): Long =
        bot.client.messages.fetchFriendLatestSequence(uin)

    public suspend fun markRead(sequence: Long, timestamp: Long = 0L) {
        bot.client.messages.markRead(asPeer(), sequence, timestamp)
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
        bot.client.messages.clickInlineKeyboardButton(asPeer(), botAppId, messageSequence, buttonId, callbackData)

    public suspend fun sendNudge(isSelf: Boolean = false) {
        bot.client.contacts.sendFriendNudge(uin, isSelf)
    }

    public suspend fun sendLike(count: Int = 1) {
        bot.client.contacts.sendProfileLike(asPeer(), count)
    }

    public suspend fun setRemark(remark: String) {
        bot.client.contacts.setFriendRemark(asPeer(), remark)
        updateInfo { it.copy(remark = remark) }
    }

    public suspend fun setCategory(categoryId: Int) {
        bot.client.contacts.setFriendCategory(asPeer(), categoryId)
        val categoryName = bot.findCachedCategoryName(categoryId)
        updateInfo {
            it.copy(
                categoryId = categoryId,
                categoryName = categoryName ?: "",
            )
        }
    }

    public suspend fun setPinned(isPinned: Boolean) {
        bot.client.contacts.setPinned(asPeer(), isPinned)
    }

    public suspend fun setDoNotDisturb(isDoNotDisturb: Boolean) {
        bot.client.contacts.setFriendDoNotDisturb(asPeer(), isDoNotDisturb)
        updateInfo { it.copy(isDoNotDisturb = isDoNotDisturb) }
    }

    public suspend fun delete(block: Boolean = false) {
        bot.client.contacts.deleteFriend(asPeer(), block)
        bot.invalidateFriend(uin)
    }

    public suspend fun uploadFile(
        fileName: String,
        source: MediaSource,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): String = bot.client.files.uploadPrivateFile(asPeer(), fileName, source, onProgress)

    public suspend fun uploadFile(
        fileName: String,
        data: ByteArray,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): String = bot.client.files.uploadPrivateFile(asPeer(), fileName, data, onProgress)

    public suspend fun getFileDownloadUrl(fileId: String, fileHash: String): String =
        bot.client.files.getPrivateFileDownloadUrl(asPeer(), fileId, fileHash)

    public suspend fun fetchUserInfo(): UserInfo =
        bot.client.contacts.fetchUserInfo(uid)

    public suspend fun fetchAvatarUrl(): String =
        bot.client.contacts.fetchAvatarUrl(uid)

    internal fun updateInfo(transform: (FriendInfo) -> FriendInfo) {
        while (true) {
            val current = infoRef.value
            val next = transform(current)
            if (infoRef.compareAndSet(current, next)) return
        }
    }

    override fun toString(): String = "${remark.ifEmpty { nickname }} ($uin)"
}
