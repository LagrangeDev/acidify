package org.ntqqrev.acidify.bot.event

import org.ntqqrev.acidify.model.*
import org.ntqqrev.acidify.model.dataline.DatalineMessage
import org.ntqqrev.acidify.model.mail.MailNotification
import org.ntqqrev.acidify.model.message.IncomingMessage

/**
 * High-level bot events produced asynchronously from [org.ntqqrev.acidify.event.ProtocolEvent]s
 * and lifecycle transitions.
 *
 * Unlike [org.ntqqrev.acidify.event.ProtocolEvent], producing a [BotEvent] may enrich raw pushes
 * with follow-up RPCs (such as resolving missing uins or querying pending group notifications)
 * without blocking the core packet reader.
 */
public sealed interface BotEvent {
    // ======== Lifecycle ========

    public data class Offline(
        public val reason: String,
        public val cause: Throwable? = null,
        public val kickInfo: KickInfo? = null,
    ) : BotEvent

    public data object Reconnected : BotEvent

    public data class SessionUpdated(
        public val session: SessionStore,
    ) : BotEvent

    // ======== Messages & Files ========

    public data class MessageReceive(
        public val message: IncomingMessage,
    ) : BotEvent

    /**
     * Cross-device Dataline (`0x211_0x7`) message from or echoed to another logged-in device
     * of the current account (e.g., "我的手机", "我的Pad", "我的电脑").
     */
    public data class DatalineMessageReceive(
        public val message: DatalineMessage,
    ) : BotEvent

    /**
     * Real-time QQ Mail notification push (`0x210_0x172`).
     */
    public data class MailNotificationReceive(
        public val notification: MailNotification,
    ) : BotEvent

    public data class VoiceTranscribed(
        public val requestId: Long,
        public val senderUin: Long,
        public val fileId: String,
        public val text: String,
    ) : BotEvent

    public data class MessageRecall(
        public val peer: Peer,
        public val sequence: Long,
        public val senderUin: Long,
        public val senderUid: String,
        public val operatorUin: Long,
        public val operatorUid: String,
        public val displaySuffix: String,
    ) : BotEvent

    public data class FriendMessageRead(
        public val friendUin: Long,
        public val friendUid: String,
        public val readSequence: Long,
        public val readTime: Long,
    ) : BotEvent

    public data class GroupMessageRead(
        public val groupUin: Long,
        public val readSequence: Long,
    ) : BotEvent

    public data class FriendFileUpload(
        public val senderUin: Long,
        public val senderUid: String,
        public val receiverUin: Long,
        public val receiverUid: String,
        public val isSelf: Boolean,
        public val fileId: String,
        public val fileName: String,
        public val fileSize: Long,
        public val fileHash: String? = null,
    ) : BotEvent

    public data class GroupFileUpload(
        public val groupUin: Long,
        public val senderUin: Long,
        public val senderUid: String,
        public val fileId: String,
        public val fileName: String,
        public val fileSize: Long,
    ) : BotEvent

    // ======== Friend & Personal Settings ========

    public data class FriendRequest(
        public val initiatorUin: Long,
        public val initiatorUid: String,
        public val comment: String,
        public val via: String,
    ) : BotEvent

    public data class FriendNudge(
        public val userUin: Long,
        public val isSelfSend: Boolean,
        public val isSelfReceive: Boolean,
        public val displayAction: String,
        public val displaySuffix: String,
        public val displayActionImgUrl: String,
    ) : BotEvent

    public data class FriendDoNotDisturbChange(
        public val friendUin: Long,
        public val friendUid: String,
        public val enabled: Boolean,
    ) : BotEvent

    public data class FriendSpecialCareChange(
        public val friendUin: Long,
        public val friendUid: String,
        public val isSpecialCare: Boolean? = null,
        public val isSpecialCareZone: Boolean? = null,
        public val specialCareRingId: String? = null,
    ) : BotEvent

    public data class FriendCategoriesChange(
        public val categories: List<FriendCategory>? = null,
    ) : BotEvent

    public data class FriendDelete(
        public val friendUin: Long,
        public val friendUid: String,
    ) : BotEvent

    public data class PinChange(
        public val peer: Peer,
        public val isPinned: Boolean,
    ) : BotEvent

    // ======== Group Management & Notifications ========

    public data class GroupAdminChange(
        public val groupUin: Long,
        public val userUin: Long,
        public val userUid: String,
        public val isSet: Boolean,
    ) : BotEvent

    public data class GroupEssenceMessageChange(
        public val groupUin: Long,
        public val sequence: Long,
        public val isSet: Boolean,
        public val operatorUin: Long,
        public val senderUin: Long,
    ) : BotEvent

    public data class GroupMemberIncrease(
        public val groupUin: Long,
        public val userUin: Long,
        public val userUid: String,
        public val operatorUin: Long? = null,
        public val operatorUid: String? = null,
        public val invitorUin: Long? = null,
        public val invitorUid: String? = null,
    ) : BotEvent

    public data class GroupMemberDecrease(
        public val groupUin: Long,
        public val userUin: Long,
        public val userUid: String,
        public val operatorUin: Long? = null,
        public val operatorUid: String? = null,
    ) : BotEvent

    public data class GroupDisband(
        public val groupUin: Long,
        public val operatorUin: Long,
        public val operatorUid: String,
    ) : BotEvent

    public data class GroupNameChange(
        public val groupUin: Long,
        public val name: String,
        public val operatorUin: Long,
        public val operatorUid: String,
    ) : BotEvent

    public data class GroupMute(
        public val groupUin: Long,
        public val userUin: Long,
        public val userUid: String,
        public val operatorUin: Long,
        public val operatorUid: String,
        public val durationSeconds: Int,
    ) : BotEvent

    public data class GroupWholeMute(
        public val groupUin: Long,
        public val operatorUin: Long,
        public val operatorUid: String,
        public val isMute: Boolean,
    ) : BotEvent

    public data class GroupNudge(
        public val groupUin: Long,
        public val senderUin: Long,
        public val receiverUin: Long,
        public val displayAction: String,
        public val displaySuffix: String,
        public val displayActionImgUrl: String,
    ) : BotEvent

    public data class GroupMessageReaction(
        public val groupUin: Long,
        public val sequence: Long,
        public val userUin: Long,
        public val userUid: String,
        public val code: String,
        public val count: Int,
        public val isAdd: Boolean,
        public val reactionType: Int = 0,
    ) : BotEvent

    public data class GroupSpecialTitleGrant(
        public val groupUin: Long,
        public val userUin: Long,
        public val specialTitle: String,
    ) : BotEvent

    public data class GroupMsgMaskChange(
        public val groupUin: Long,
        public val msgMask: GroupMsgMask?,
    ) : BotEvent

    public data class GroupJoinRequest(
        public val groupUin: Long,
        public val notificationSeq: Long,
        public val isFiltered: Boolean,
        public val initiatorUin: Long,
        public val initiatorUid: String,
        public val comment: String,
    ) : BotEvent

    public data class GroupInvitedJoinRequest(
        public val groupUin: Long,
        public val notificationSeq: Long,
        public val invitorUin: Long,
        public val invitorUid: String,
        public val targetUin: Long,
        public val targetUid: String,
    ) : BotEvent

    public data class GroupInvitation(
        public val groupUin: Long,
        public val invitationSeq: Long,
        public val initiatorUin: Long,
        public val initiatorUid: String,
    ) : BotEvent
}
