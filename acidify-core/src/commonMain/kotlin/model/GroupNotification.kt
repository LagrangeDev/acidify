package org.ntqqrev.acidify.model

/**
 * Group notification entry.
 */
public sealed interface GroupNotification {
    public val groupUin: Long
    public val groupName: String
    public val notificationSeq: Long
    public val time: Long
    public val isFiltered: Boolean
    public val warningTips: String

    /**
     * Request from a user to join the group (`notifyType = 1`).
     */
    public data class JoinRequest(
        public override val groupUin: Long,
        public override val notificationSeq: Long,
        public override val isFiltered: Boolean,
        public val initiatorUin: Long,
        public val initiatorUid: String,
        public val state: RequestState,
        public val operatorUin: Long?,
        public val operatorUid: String?,
        public val comment: String,
        public override val groupName: String = "",
        public override val time: Long = 0L,
        public override val warningTips: String = "",
        public val suspiciousCode: Long = 0L,
    ) : GroupNotification

    /**
     * Invitation from a group member for the current account to join the group (`notifyType = 2`).
     */
    public data class Invitation(
        public override val groupUin: Long,
        public override val notificationSeq: Long,
        public val initiatorUin: Long,
        public val initiatorUid: String,
        public val state: RequestState,
        public val operatorUin: Long?,
        public val operatorUid: String?,
        public val comment: String = "",
        public override val groupName: String = "",
        public override val time: Long = 0L,
        public override val isFiltered: Boolean = false,
        public override val warningTips: String = "",
        public val invitationExt: InvitationExt? = null,
    ) : GroupNotification

    /**
     * Group admin promotion or demotion notification (`notifyType = 3, 15, 16`).
     */
    public data class AdminChange(
        public override val groupUin: Long,
        public override val notificationSeq: Long,
        public val targetUserUin: Long,
        public val targetUserUid: String,
        public val isSet: Boolean,
        public val operatorUin: Long,
        public val operatorUid: String,
        public override val groupName: String = "",
        public override val time: Long = 0L,
        public override val isFiltered: Boolean = false,
        public override val warningTips: String = "",
    ) : GroupNotification

    /**
     * Notification that a group member (including the current account) was kicked (`notifyType = 6, 7`).
     */
    public data class Kick(
        public override val groupUin: Long,
        public override val notificationSeq: Long,
        public val targetUserUin: Long,
        public val targetUserUid: String,
        public val operatorUin: Long,
        public val operatorUid: String,
        public override val groupName: String = "",
        public override val time: Long = 0L,
        public override val isFiltered: Boolean = false,
        public override val warningTips: String = "",
    ) : GroupNotification

    /**
     * Notification that a group member left voluntarily (`notifyType = 13`).
     */
    public data class Quit(
        public override val groupUin: Long,
        public override val notificationSeq: Long,
        public val targetUserUin: Long,
        public val targetUserUid: String,
        public override val groupName: String = "",
        public override val time: Long = 0L,
        public override val isFiltered: Boolean = false,
        public override val warningTips: String = "",
    ) : GroupNotification

    /**
     * Notification that a group was disbanded (`notifyType = 8`).
     */
    public data class Disband(
        public override val groupUin: Long,
        public override val notificationSeq: Long,
        public val operatorUin: Long?,
        public val operatorUid: String?,
        public override val groupName: String = "",
        public override val time: Long = 0L,
        public override val isFiltered: Boolean = false,
        public override val warningTips: String = "",
    ) : GroupNotification

    /**
     * Notification that group ownership was transferred (`notifyType = 17, 19`).
     */
    public data class Transfer(
        public override val groupUin: Long,
        public override val notificationSeq: Long,
        public val oldOwnerUin: Long,
        public val oldOwnerUid: String,
        public val newOwnerUin: Long,
        public val newOwnerUid: String,
        public override val groupName: String = "",
        public override val time: Long = 0L,
        public override val isFiltered: Boolean = false,
        public override val warningTips: String = "",
    ) : GroupNotification

    /**
     * Request for an invited user to join the group (`notifyType = 22`).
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
        public val comment: String = "",
        public override val groupName: String = "",
        public override val time: Long = 0L,
        public override val isFiltered: Boolean = false,
        public override val warningTips: String = "",
        public val invitationExt: InvitationExt? = null,
        public val suspiciousCode: Long = 0L,
    ) : GroupNotification

    /**
     * Notification that an invited user refused to join the group (`notifyType = 10`).
     */
    public data class InvitationRefused(
        public override val groupUin: Long,
        public override val notificationSeq: Long,
        public val targetUserUin: Long,
        public val targetUserUid: String,
        public val initiatorUin: Long? = null,
        public val initiatorUid: String? = null,
        public val comment: String = "",
        public override val groupName: String = "",
        public override val time: Long = 0L,
        public override val isFiltered: Boolean = false,
        public override val warningTips: String = "",
        public val invitationExt: InvitationExt? = null,
    ) : GroupNotification

    /**
     * Notification that a group join request was refused by an administrator (`notifyType = 11`).
     */
    public data class JoinRequestRefused(
        public override val groupUin: Long,
        public override val notificationSeq: Long,
        public val targetUserUin: Long,
        public val targetUserUid: String,
        public val operatorUin: Long?,
        public val operatorUid: String?,
        public val comment: String = "",
        public override val groupName: String = "",
        public override val time: Long = 0L,
        public override val isFiltered: Boolean = false,
        public override val warningTips: String = "",
        public val invitationExt: InvitationExt? = null,
    ) : GroupNotification

    /**
     * Notification that a user joined the group directly or via administrator approval (`notifyType = 12, 35`).
     */
    public data class Joined(
        public override val groupUin: Long,
        public override val notificationSeq: Long,
        public val targetUserUin: Long,
        public val targetUserUid: String,
        public val byAdministrator: Boolean,
        public val invitorUin: Long? = null,
        public val invitorUid: String? = null,
        public val operatorUin: Long? = null,
        public val operatorUid: String? = null,
        public val comment: String = "",
        public override val groupName: String = "",
        public override val time: Long = 0L,
        public override val isFiltered: Boolean = false,
        public override val warningTips: String = "",
        public val invitationExt: InvitationExt? = null,
    ) : GroupNotification

    /**
     * Extension metadata attached to group invitation notifications.
     */
    public data class InvitationExt(
        public val srcType: Int,
        public val groupUin: Long,
        public val waitStatus: WaitStatus,
    ) {
        /**
         * Wait status in group invitation extension info.
         */
        public enum class WaitStatus(public val value: Int) {
            /** Initial / default state. */
            INIT(0),

            /** Waiting for administrator approval. */
            WAIT_TO_APPROVE(1),

            /** Joined the group. */
            JOINED(2),

            /** Refused by administrator. */
            REFUSED_BY_ADMIN(3),

            /** Automatically joined the group. */
            AUTO_JOINED(4),
            ;

            public companion object {
                public fun from(value: Int): WaitStatus =
                    entries.firstOrNull { it.value == value } ?: INIT
            }
        }
    }
}
