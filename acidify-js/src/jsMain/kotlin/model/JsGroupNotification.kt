package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.GroupNotification

@JsExport
@JsName("GroupNotification")
public class JsGroupNotification internal constructor(
    public val type: String,
    public val groupUin: Long,
    public val notificationSeq: Long,
    public val isFiltered: Boolean? = null,
    public val initiatorUin: Long? = null,
    public val initiatorUid: String? = null,
    public val targetUserUin: Long? = null,
    public val targetUserUid: String? = null,
    public val state: String? = null,
    public val operatorUin: Long? = null,
    public val operatorUid: String? = null,
    public val comment: String? = null,
    public val isSet: Boolean? = null,
)

@JsExport
@JsName("GroupNotificationsPage")
public class JsGroupNotificationsPage internal constructor(
    public val notifications: Array<JsGroupNotification>,
    public val nextSequence: Long?,
)

internal fun GroupNotification.toJs(): JsGroupNotification = when (this) {
    is GroupNotification.JoinRequest -> JsGroupNotification(
        type = "joinRequest",
        groupUin = groupUin,
        notificationSeq = notificationSeq,
        isFiltered = isFiltered,
        initiatorUin = initiatorUin,
        initiatorUid = initiatorUid,
        state = state.toJs(),
        operatorUin = operatorUin,
        operatorUid = operatorUid,
        comment = comment,
    )

    is GroupNotification.AdminChange -> JsGroupNotification(
        type = "adminChange",
        groupUin = groupUin,
        notificationSeq = notificationSeq,
        targetUserUin = targetUserUin,
        targetUserUid = targetUserUid,
        isSet = isSet,
        operatorUin = operatorUin,
        operatorUid = operatorUid,
    )

    is GroupNotification.Kick -> JsGroupNotification(
        type = "kick",
        groupUin = groupUin,
        notificationSeq = notificationSeq,
        targetUserUin = targetUserUin,
        targetUserUid = targetUserUid,
        operatorUin = operatorUin,
        operatorUid = operatorUid,
    )

    is GroupNotification.Quit -> JsGroupNotification(
        type = "quit",
        groupUin = groupUin,
        notificationSeq = notificationSeq,
        targetUserUin = targetUserUin,
        targetUserUid = targetUserUid,
    )

    is GroupNotification.InvitedJoinRequest -> JsGroupNotification(
        type = "invitedJoinRequest",
        groupUin = groupUin,
        notificationSeq = notificationSeq,
        initiatorUin = initiatorUin,
        initiatorUid = initiatorUid,
        targetUserUin = targetUserUin,
        targetUserUid = targetUserUid,
        state = state.toJs(),
        operatorUin = operatorUin,
        operatorUid = operatorUid,
    )
}
