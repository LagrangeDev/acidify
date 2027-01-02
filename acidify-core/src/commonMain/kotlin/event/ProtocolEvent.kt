package org.ntqqrev.acidify.event

import org.ntqqrev.acidify.model.GroupMsgMask
import org.ntqqrev.acidify.model.KickInfo
import org.ntqqrev.acidify.model.Peer
import org.ntqqrev.acidify.model.SessionStore
import org.ntqqrev.acidify.model.dataline.DatalineMessage
import org.ntqqrev.acidify.model.mail.MailNotification
import org.ntqqrev.acidify.model.message.IncomingMessage

/**
 * Pure, side-effect-free protocol events decoded directly from server pushes or lifecycle transitions.
 *
 * Decoding a [ProtocolEvent] never mutates caches or performs extra network RPCs.
 * Higher-level enrichment (such as resolving missing uins or fetching full join-request metadata)
 * belongs in `acidify-bot`.
 */
public sealed interface ProtocolEvent {
    // ======== Lifecycle ========

    public data class SessionUpdated(
        public val session: SessionStore,
    ) : ProtocolEvent

    public data class Disconnected(
        public val reason: String,
        public val cause: Throwable? = null,
        public val kickInfo: KickInfo? = null,
        public val reconnectable: Boolean = true,
    ) : ProtocolEvent

    // ======== Messages & Files ========

    public data class MessageReceived(
        public val message: IncomingMessage,
    ) : ProtocolEvent

    /**
     * Cross-device Dataline (`0x211_0x7`, `chat_type = 8`) message received from or echoed to
     * another logged-in device of the current account (e.g., "我的手机", "我的Pad", "我的电脑").
     */
    public data class DatalineMessageReceived(
        public val message: DatalineMessage,
    ) : ProtocolEvent

    /**
     * Real-time QQ Mail notification push (`0x210_0x172`).
     */
    public data class MailNotificationReceived(
        public val notification: MailNotification,
    ) : ProtocolEvent

    public data class VoiceTranscribed(
        public val requestId: Long,
        public val senderUin: Long,
        public val fileId: String,
        public val text: String,
    ) : ProtocolEvent

    public data class FriendFileUploaded(
        public val senderUin: Long,
        public val senderUid: String,
        public val receiverUin: Long,
        public val receiverUid: String,
        public val isSelf: Boolean,
        public val fileId: String,
        public val fileName: String,
        public val fileSize: Long,
        public val fileHash: String? = null,
    ) : ProtocolEvent

    public data class GroupFileUploaded(
        public val groupUin: Long,
        public val senderUin: Long,
        public val senderUid: String,
        public val fileId: String,
        public val fileName: String,
        public val fileSize: Long,
    ) : ProtocolEvent

    // ======== Recalls & Read Receipts ========

    public data class MessageRecalled(
        public val peer: Peer,
        public val sequence: Long,
        public val senderUin: Long? = null,
        public val senderUid: String,
        public val operatorUin: Long? = null,
        public val operatorUid: String,
        public val displaySuffix: String = "",
    ) : ProtocolEvent

    public data class ReadReceipt(
        public val peer: Peer,
        public val readSequence: Long,
        public val readTime: Long = 0L,
    ) : ProtocolEvent

    // ======== Friend & Personal Settings ========

    public data class FriendRequestReceived(
        public val initiatorUin: Long,
        public val initiatorUid: String,
        public val comment: String,
        public val via: String,
    ) : ProtocolEvent

    public data class FriendNudge(
        public val userUin: Long,
        public val isSelfSend: Boolean,
        public val isSelfReceive: Boolean,
        public val displayAction: String,
        public val displaySuffix: String,
        public val displayActionImgUrl: String,
    ) : ProtocolEvent

    public data class FriendDoNotDisturbChanged(
        public val friendUin: Long? = null,
        public val friendUid: String,
        public val enabled: Boolean,
    ) : ProtocolEvent

    /**
     * Friend special care setting change push (`0x210_0x27` SNS flag keys `13573`, `13572`, `13580`).
     *
     * Each nullable property is non-null only when that corresponding flag was updated in this push.
     * When [isSpecialCareZone] transitions to `true`, [isSpecialCare] is also set to `true` to match NTQQ behavior.
     */
    public data class FriendSpecialCareChanged(
        public val friendUin: Long? = null,
        public val friendUid: String,
        public val isSpecialCare: Boolean? = null,
        public val isSpecialCareZone: Boolean? = null,
        public val specialCareRingId: String? = null,
    ) : ProtocolEvent

    /**
     * Raw server notification that friend categories were added, deleted, renamed, reordered,
     * or had members moved (`0x210_0x27`, `op` in `0..4`); does not trigger an implicit RPC.
     */
    public data object FriendCategoriesChanged : ProtocolEvent

    /**
     * Friend deletion push (`0x210_0x27`, `op == 5`, `msg_del_friend` field 14).
     *
     * Fired when a friend is removed from the current account's buddy list (either deleted on
     * another logged-in device or bidirectionally deleted by the peer).
     */
    public data class FriendDeleted(
        public val friendUin: Long? = null,
        public val friendUid: String,
    ) : ProtocolEvent

    public data class PinChanged(
        public val peer: Peer,
        public val isPinned: Boolean,
    ) : ProtocolEvent

    // ======== Group Management & Notifications ========

    public data class GroupAdminChanged(
        public val groupUin: Long,
        public val userUin: Long? = null,
        public val userUid: String,
        public val isSet: Boolean,
    ) : ProtocolEvent

    public data class GroupEssenceMessageChanged(
        public val groupUin: Long,
        public val sequence: Long,
        public val isSet: Boolean,
        public val operatorUin: Long,
        public val senderUin: Long,
    ) : ProtocolEvent

    public data class GroupMemberIncreased(
        public val groupUin: Long,
        public val userUin: Long? = null,
        public val userUid: String,
        public val operatorUin: Long? = null,
        public val operatorUid: String? = null,
        public val invitorUin: Long? = null,
        public val invitorUid: String? = null,
    ) : ProtocolEvent

    public data class GroupMemberDecreased(
        public val groupUin: Long,
        public val userUin: Long? = null,
        public val userUid: String,
        public val operatorUin: Long? = null,
        public val operatorUid: String? = null,
    ) : ProtocolEvent

    public data class GroupDisbanded(
        public val groupUin: Long,
        public val operatorUin: Long? = null,
        public val operatorUid: String,
    ) : ProtocolEvent

    public data class GroupNameChanged(
        public val groupUin: Long,
        public val name: String,
        public val operatorUin: Long? = null,
        public val operatorUid: String,
    ) : ProtocolEvent

    public data class GroupMuted(
        public val groupUin: Long,
        public val userUin: Long? = null,
        public val userUid: String,
        public val operatorUin: Long? = null,
        public val operatorUid: String,
        public val durationSeconds: Int,
    ) : ProtocolEvent

    public data class GroupWholeMuted(
        public val groupUin: Long,
        public val operatorUin: Long? = null,
        public val operatorUid: String,
        public val isMute: Boolean,
    ) : ProtocolEvent

    public data class GroupNudge(
        public val groupUin: Long,
        public val senderUin: Long,
        public val receiverUin: Long,
        public val displayAction: String,
        public val displaySuffix: String,
        public val displayActionImgUrl: String,
    ) : ProtocolEvent

    public data class GroupReactionChanged(
        public val groupUin: Long,
        public val sequence: Long,
        public val userUin: Long? = null,
        public val userUid: String,
        public val code: String,
        public val count: Int,
        public val isAdd: Boolean,
        public val reactionType: Int = 0,
    ) : ProtocolEvent

    public data class GroupSpecialTitleGranted(
        public val groupUin: Long,
        public val userUin: Long,
        public val specialTitle: String,
    ) : ProtocolEvent

    /**
     * Group message notification mask change push.
     *
     * @property msgMask Updated mask if present in the push, or `null` when the push only
     * signals that the group mask changed and must be fetched separately by a higher layer.
     */
    public data class GroupMsgMaskChanged(
        public val groupUin: Long,
        public val msgMask: GroupMsgMask? = null,
    ) : ProtocolEvent

    /**
     * Raw server notification that a join request arrived; does not trigger an implicit RPC.
     */
    public data class GroupJoinRequestPush(
        public val groupUin: Long,
        public val memberUid: String,
        public val memberUin: Long? = null,
        public val comment: String = "",
    ) : ProtocolEvent

    /**
     * Raw server notification that a member invited another user into a group; does not trigger an implicit RPC.
     */
    public data class GroupInvitedJoinRequestPush(
        public val groupUin: Long,
        public val invitorUid: String,
        public val invitorUin: Long? = null,
        public val targetUid: String,
        public val targetUin: Long? = null,
    ) : ProtocolEvent

    /**
     * Raw server notification that the current account was invited to join a group; does not trigger an implicit RPC.
     */
    public data class GroupInvitationPush(
        public val groupUin: Long,
        public val invitorUid: String,
        public val invitorUin: Long? = null,
        public val invitationSeq: Long = 0L,
    ) : ProtocolEvent
}
