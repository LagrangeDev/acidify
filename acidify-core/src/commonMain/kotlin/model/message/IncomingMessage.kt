package org.ntqqrev.acidify.model.message

import org.ntqqrev.acidify.internal.proto.message.CommonMessage
import org.ntqqrev.acidify.model.GroupMemberRole
import org.ntqqrev.acidify.model.Peer

/**
 * Decoded incoming message from a friend, group, or temporary conversation.
 */
public data class IncomingMessage(
    public val peer: Peer,
    public val sequence: Long,
    public val timestamp: Long,
    public val senderUin: Long,
    public val senderUid: String,
    public val clientSequence: Long,
    public val random: Int,
    public val messageUid: Long,
    public val segments: List<IncomingSegment>,
    public val extraInfo: ExtraInfo? = null,
    public val reactions: List<Reaction> = emptyList(),
    public val inlineKeyboard: InlineKeyboard? = null,
) {
    internal var raw: CommonMessage? = null

    public val scene: MessageScene
        get() = when (peer) {
            is Peer.Friend -> MessageScene.FRIEND
            is Peer.Group -> MessageScene.GROUP
            is Peer.Temp -> MessageScene.TEMP
        }

    public val peerUin: Long
        get() = peer.uin

    public val peerUid: String
        get() = when (peer) {
            is Peer.Friend -> peer.uid.orEmpty()
            is Peer.Group -> peer.uin.toString()
            is Peer.Temp -> peer.uid.orEmpty()
        }

    /**
     * Sender group metadata embedded in group messages.
     */
    public data class ExtraInfo(
        public val nick: String,
        public val groupCard: String,
        public val role: GroupMemberRole,
        public val specialTitle: String,
        public val level: Int,
    )

    /**
     * Aggregated emoji/face reaction count attached to a message.
     *
     * @property type `1` for QQ face, `2` for system emoji.
     */
    public data class Reaction(
        public val faceId: String,
        public val type: Int,
        public val count: Int,
        public val isAdded: Boolean,
    )
}
