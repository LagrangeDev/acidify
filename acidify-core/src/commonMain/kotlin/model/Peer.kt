package org.ntqqrev.acidify.model

/**
 * Conversation target. Passing a known [uid] lets IM hosts avoid extra identity lookups.
 */
public sealed interface Peer {
    public val uin: Long

    public data class Friend(
        public override val uin: Long,
        public val uid: String? = null,
    ) : Peer

    public data class Group(
        public override val uin: Long,
    ) : Peer

    public data class Temp(
        public val groupUin: Long,
        public override val uin: Long,
        public val uid: String? = null,
    ) : Peer
}
