package org.ntqqrev.acidify.event

import org.ntqqrev.acidify.model.GroupMsgMask
import org.ntqqrev.acidify.model.Peer
import org.ntqqrev.acidify.model.SessionStore
import org.ntqqrev.acidify.model.message.IncomingMessage

/**
 * Pure, side-effect-free protocol events decoded directly from server pushes or lifecycle transitions.
 *
 * Decoding a [ProtocolEvent] never mutates caches or performs extra network RPCs.
 * Higher-level enrichment (such as fetching full join-request metadata) belongs in `acidify-bot`.
 */
public sealed interface ProtocolEvent {
    public data class SessionUpdated(
        public val session: SessionStore,
    ) : ProtocolEvent

    public data class Disconnected(
        public val reason: String,
        public val cause: Throwable? = null,
    ) : ProtocolEvent

    public data class MessageReceived(
        public val message: IncomingMessage,
    ) : ProtocolEvent

    public data class MessageRecalled(
        public val peer: Peer,
        public val sequence: Long,
        public val operatorUin: Long,
        public val displaySuffix: String = "",
    ) : ProtocolEvent

    public data class ReadReceipt(
        public val peer: Peer,
        public val readSequence: Long,
        public val readTime: Long = 0L,
    ) : ProtocolEvent

    public data class PinChanged(
        public val peer: Peer,
        public val isPinned: Boolean,
    ) : ProtocolEvent

    public data class GroupMsgMaskChanged(
        public val groupUin: Long,
        public val msgMask: GroupMsgMask,
    ) : ProtocolEvent

    /**
     * Raw server notification that a join request arrived; does not trigger an implicit RPC.
     */
    public data class GroupJoinRequestPush(
        public val groupUin: Long,
        public val memberUid: String,
    ) : ProtocolEvent
}
