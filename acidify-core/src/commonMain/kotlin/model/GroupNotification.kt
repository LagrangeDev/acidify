package org.ntqqrev.acidify.model

/**
 * Group notification entry.
 */
public sealed interface GroupNotification {
    public val groupUin: Long
    public val notificationSeq: Long

    /**
     * Request from a user to join the group.
     */
    public data class JoinRequest(
        public override val groupUin: Long,
        public override val notificationSeq: Long,
        public val isFiltered: Boolean,
        public val initiatorUin: Long,
        public val initiatorUid: String,
        public val state: RequestState,
        public val operatorUin: Long?,
        public val operatorUid: String?,
        public val comment: String,
    ) : GroupNotification

    /**
     * Group admin promotion or demotion notification.
     */
    public data class AdminChange(
        public override val groupUin: Long,
        public override val notificationSeq: Long,
        public val targetUserUin: Long,
        public val targetUserUid: String,
        public val isSet: Boolean,
        public val operatorUin: Long,
        public val operatorUid: String,
    ) : GroupNotification

    /**
     * Notification that a group member was kicked.
     */
    public data class Kick(
        public override val groupUin: Long,
        public override val notificationSeq: Long,
        public val targetUserUin: Long,
        public val targetUserUid: String,
        public val operatorUin: Long,
        public val operatorUid: String,
    ) : GroupNotification

    /**
     * Notification that a group member left voluntarily.
     */
    public data class Quit(
        public override val groupUin: Long,
        public override val notificationSeq: Long,
        public val targetUserUin: Long,
        public val targetUserUid: String,
    ) : GroupNotification

    /**
     * Request for an invited user to join the group.
     */
    public data class InvitedJoinRequest(
        public override val groupUin: Long,
        public override val notificationSeq: Long,
        public val initiatorUin: Long,
        public val initiatorUid: String,
        public val targetUserUin: Long,
        public val targetUserUid: String,
        public val state: RequestState,
        public val operatorUin: Long?,
        public val operatorUid: String?,
    ) : GroupNotification
}
