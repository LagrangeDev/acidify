package org.ntqqrev.acidify.js.event

import org.ntqqrev.acidify.ConnectionState
import org.ntqqrev.acidify.event.ProtocolEvent
import org.ntqqrev.acidify.js.model.JsIncomingMessage
import org.ntqqrev.acidify.js.model.JsPeer
import org.ntqqrev.acidify.js.model.toJs

@JsExport
@JsName("ConnectionState")
public class JsConnectionState internal constructor(
    public val state: String,
    public val uin: Long? = null,
    public val uid: String? = null,
)

internal fun ConnectionState.toJs(): JsConnectionState = when (this) {
    ConnectionState.Disconnected -> JsConnectionState(state = "disconnected")
    ConnectionState.Connecting -> JsConnectionState(state = "connecting")
    ConnectionState.Connected -> JsConnectionState(state = "connected")
    is ConnectionState.Online -> JsConnectionState(state = "online", uin = uin, uid = uid)
    ConnectionState.Closing -> JsConnectionState(state = "closing")
}

@JsExport
@JsName("SessionUpdatedEvent")
public class JsSessionUpdatedEvent internal constructor(
    public val sessionJson: String,
)

@JsExport
@JsName("DisconnectedEvent")
public class JsDisconnectedEvent internal constructor(
    public val reason: String,
    public val causeMessage: String?,
)

@JsExport
@JsName("MessageReceivedEvent")
public class JsMessageReceivedEvent internal constructor(
    public val message: JsIncomingMessage,
)

@JsExport
@JsName("FriendFileUploadedEvent")
public class JsFriendFileUploadedEvent internal constructor(
    public val senderUin: Long,
    public val senderUid: String,
    public val receiverUin: Long,
    public val receiverUid: String,
    public val isSelf: Boolean,
    public val fileId: String,
    public val fileName: String,
    public val fileSize: Long,
    public val fileHash: String?,
)

@JsExport
@JsName("GroupFileUploadedEvent")
public class JsGroupFileUploadedEvent internal constructor(
    public val groupUin: Long,
    public val senderUin: Long,
    public val senderUid: String,
    public val fileId: String,
    public val fileName: String,
    public val fileSize: Long,
)

@JsExport
@JsName("MessageRecalledEvent")
public class JsMessageRecalledEvent internal constructor(
    public val peer: JsPeer,
    public val sequence: Long,
    public val senderUin: Long?,
    public val senderUid: String,
    public val operatorUin: Long?,
    public val operatorUid: String,
    public val displaySuffix: String,
)

@JsExport
@JsName("ReadReceiptEvent")
public class JsReadReceiptEvent internal constructor(
    public val peer: JsPeer,
    public val readSequence: Long,
    public val readTime: Long,
)

@JsExport
@JsName("FriendRequestReceivedEvent")
public class JsFriendRequestReceivedEvent internal constructor(
    public val initiatorUin: Long,
    public val initiatorUid: String,
    public val comment: String,
    public val via: String,
)

@JsExport
@JsName("FriendNudgeEvent")
public class JsFriendNudgeEvent internal constructor(
    public val userUin: Long,
    public val isSelfSend: Boolean,
    public val isSelfReceive: Boolean,
    public val displayAction: String,
    public val displaySuffix: String,
    public val displayActionImgUrl: String,
)

@JsExport
@JsName("FriendDoNotDisturbChangedEvent")
public class JsFriendDoNotDisturbChangedEvent internal constructor(
    public val friendUin: Long?,
    public val friendUid: String,
    public val enabled: Boolean,
)

@JsExport
@JsName("PinChangedEvent")
public class JsPinChangedEvent internal constructor(
    public val peer: JsPeer,
    public val isPinned: Boolean,
)

@JsExport
@JsName("GroupAdminChangedEvent")
public class JsGroupAdminChangedEvent internal constructor(
    public val groupUin: Long,
    public val userUin: Long?,
    public val userUid: String,
    public val isSet: Boolean,
)

@JsExport
@JsName("GroupEssenceMessageChangedEvent")
public class JsGroupEssenceMessageChangedEvent internal constructor(
    public val groupUin: Long,
    public val sequence: Long,
    public val isSet: Boolean,
    public val operatorUin: Long,
    public val senderUin: Long,
)

@JsExport
@JsName("GroupMemberIncreasedEvent")
public class JsGroupMemberIncreasedEvent internal constructor(
    public val groupUin: Long,
    public val userUin: Long?,
    public val userUid: String,
    public val operatorUin: Long?,
    public val operatorUid: String?,
    public val invitorUin: Long?,
    public val invitorUid: String?,
)

@JsExport
@JsName("GroupMemberDecreasedEvent")
public class JsGroupMemberDecreasedEvent internal constructor(
    public val groupUin: Long,
    public val userUin: Long?,
    public val userUid: String,
    public val operatorUin: Long?,
    public val operatorUid: String?,
)

@JsExport
@JsName("GroupDisbandedEvent")
public class JsGroupDisbandedEvent internal constructor(
    public val groupUin: Long,
    public val operatorUin: Long?,
    public val operatorUid: String,
)

@JsExport
@JsName("GroupNameChangedEvent")
public class JsGroupNameChangedEvent internal constructor(
    public val groupUin: Long,
    public val name: String,
    public val operatorUin: Long?,
    public val operatorUid: String,
)

@JsExport
@JsName("GroupMutedEvent")
public class JsGroupMutedEvent internal constructor(
    public val groupUin: Long,
    public val userUin: Long?,
    public val userUid: String,
    public val operatorUin: Long?,
    public val operatorUid: String,
    public val durationSeconds: Int,
)

@JsExport
@JsName("GroupWholeMutedEvent")
public class JsGroupWholeMutedEvent internal constructor(
    public val groupUin: Long,
    public val operatorUin: Long?,
    public val operatorUid: String,
    public val isMute: Boolean,
)

@JsExport
@JsName("GroupNudgeEvent")
public class JsGroupNudgeEvent internal constructor(
    public val groupUin: Long,
    public val senderUin: Long,
    public val receiverUin: Long,
    public val displayAction: String,
    public val displaySuffix: String,
    public val displayActionImgUrl: String,
)

@JsExport
@JsName("GroupReactionChangedEvent")
public class JsGroupReactionChangedEvent internal constructor(
    public val groupUin: Long,
    public val sequence: Long,
    public val userUin: Long?,
    public val userUid: String,
    public val code: String,
    public val count: Int,
    public val isAdd: Boolean,
    public val reactionType: Int,
)

@JsExport
@JsName("GroupSpecialTitleGrantedEvent")
public class JsGroupSpecialTitleGrantedEvent internal constructor(
    public val groupUin: Long,
    public val userUin: Long,
    public val specialTitle: String,
)

@JsExport
@JsName("GroupMsgMaskChangedEvent")
public class JsGroupMsgMaskChangedEvent internal constructor(
    public val groupUin: Long,
    public val msgMask: String?,
)

@JsExport
@JsName("GroupJoinRequestPushEvent")
public class JsGroupJoinRequestPushEvent internal constructor(
    public val groupUin: Long,
    public val memberUid: String,
    public val memberUin: Long?,
    public val comment: String,
)

@JsExport
@JsName("GroupInvitedJoinRequestPushEvent")
public class JsGroupInvitedJoinRequestPushEvent internal constructor(
    public val groupUin: Long,
    public val invitorUid: String,
    public val invitorUin: Long?,
    public val targetUid: String,
    public val targetUin: Long?,
)

@JsExport
@JsName("GroupInvitationPushEvent")
public class JsGroupInvitationPushEvent internal constructor(
    public val groupUin: Long,
    public val invitorUid: String,
    public val invitorUin: Long?,
    public val invitationSeq: Long,
)

@JsExport
@JsName("ProtocolEvent")
public class JsProtocolEvent internal constructor(
    public val type: String,
    public val sessionUpdated: JsSessionUpdatedEvent? = null,
    public val disconnected: JsDisconnectedEvent? = null,
    public val messageReceived: JsMessageReceivedEvent? = null,
    public val friendFileUploaded: JsFriendFileUploadedEvent? = null,
    public val groupFileUploaded: JsGroupFileUploadedEvent? = null,
    public val messageRecalled: JsMessageRecalledEvent? = null,
    public val readReceipt: JsReadReceiptEvent? = null,
    public val friendRequestReceived: JsFriendRequestReceivedEvent? = null,
    public val friendNudge: JsFriendNudgeEvent? = null,
    public val friendDoNotDisturbChanged: JsFriendDoNotDisturbChangedEvent? = null,
    public val pinChanged: JsPinChangedEvent? = null,
    public val groupAdminChanged: JsGroupAdminChangedEvent? = null,
    public val groupEssenceMessageChanged: JsGroupEssenceMessageChangedEvent? = null,
    public val groupMemberIncreased: JsGroupMemberIncreasedEvent? = null,
    public val groupMemberDecreased: JsGroupMemberDecreasedEvent? = null,
    public val groupDisbanded: JsGroupDisbandedEvent? = null,
    public val groupNameChanged: JsGroupNameChangedEvent? = null,
    public val groupMuted: JsGroupMutedEvent? = null,
    public val groupWholeMuted: JsGroupWholeMutedEvent? = null,
    public val groupNudge: JsGroupNudgeEvent? = null,
    public val groupReactionChanged: JsGroupReactionChangedEvent? = null,
    public val groupSpecialTitleGranted: JsGroupSpecialTitleGrantedEvent? = null,
    public val groupMsgMaskChanged: JsGroupMsgMaskChangedEvent? = null,
    public val groupJoinRequestPush: JsGroupJoinRequestPushEvent? = null,
    public val groupInvitedJoinRequestPush: JsGroupInvitedJoinRequestPushEvent? = null,
    public val groupInvitationPush: JsGroupInvitationPushEvent? = null,
)

internal fun ProtocolEvent.toJs(): JsProtocolEvent = when (this) {
    is ProtocolEvent.SessionUpdated -> JsProtocolEvent(
        type = "sessionUpdated",
        sessionUpdated = JsSessionUpdatedEvent(sessionJson = session.toJson()),
    )

    is ProtocolEvent.Disconnected -> JsProtocolEvent(
        type = "disconnected",
        disconnected = JsDisconnectedEvent(
            reason = reason,
            causeMessage = cause?.message ?: cause?.toString(),
        ),
    )

    is ProtocolEvent.MessageReceived -> JsProtocolEvent(
        type = "messageReceived",
        messageReceived = JsMessageReceivedEvent(message = message.toJs()),
    )

    is ProtocolEvent.FriendFileUploaded -> JsProtocolEvent(
        type = "friendFileUploaded",
        friendFileUploaded = JsFriendFileUploadedEvent(
            senderUin = senderUin,
            senderUid = senderUid,
            receiverUin = receiverUin,
            receiverUid = receiverUid,
            isSelf = isSelf,
            fileId = fileId,
            fileName = fileName,
            fileSize = fileSize,
            fileHash = fileHash,
        ),
    )

    is ProtocolEvent.GroupFileUploaded -> JsProtocolEvent(
        type = "groupFileUploaded",
        groupFileUploaded = JsGroupFileUploadedEvent(
            groupUin = groupUin,
            senderUin = senderUin,
            senderUid = senderUid,
            fileId = fileId,
            fileName = fileName,
            fileSize = fileSize,
        ),
    )

    is ProtocolEvent.MessageRecalled -> JsProtocolEvent(
        type = "messageRecalled",
        messageRecalled = JsMessageRecalledEvent(
            peer = peer.toJs(),
            sequence = sequence,
            senderUin = senderUin,
            senderUid = senderUid,
            operatorUin = operatorUin,
            operatorUid = operatorUid,
            displaySuffix = displaySuffix,
        ),
    )

    is ProtocolEvent.ReadReceipt -> JsProtocolEvent(
        type = "readReceipt",
        readReceipt = JsReadReceiptEvent(
            peer = peer.toJs(),
            readSequence = readSequence,
            readTime = readTime,
        ),
    )

    is ProtocolEvent.FriendRequestReceived -> JsProtocolEvent(
        type = "friendRequestReceived",
        friendRequestReceived = JsFriendRequestReceivedEvent(
            initiatorUin = initiatorUin,
            initiatorUid = initiatorUid,
            comment = comment,
            via = via,
        ),
    )

    is ProtocolEvent.FriendNudge -> JsProtocolEvent(
        type = "friendNudge",
        friendNudge = JsFriendNudgeEvent(
            userUin = userUin,
            isSelfSend = isSelfSend,
            isSelfReceive = isSelfReceive,
            displayAction = displayAction,
            displaySuffix = displaySuffix,
            displayActionImgUrl = displayActionImgUrl,
        ),
    )

    is ProtocolEvent.FriendDoNotDisturbChanged -> JsProtocolEvent(
        type = "friendDoNotDisturbChanged",
        friendDoNotDisturbChanged = JsFriendDoNotDisturbChangedEvent(
            friendUin = friendUin,
            friendUid = friendUid,
            enabled = enabled,
        ),
    )

    is ProtocolEvent.PinChanged -> JsProtocolEvent(
        type = "pinChanged",
        pinChanged = JsPinChangedEvent(
            peer = peer.toJs(),
            isPinned = isPinned,
        ),
    )

    is ProtocolEvent.GroupAdminChanged -> JsProtocolEvent(
        type = "groupAdminChanged",
        groupAdminChanged = JsGroupAdminChangedEvent(
            groupUin = groupUin,
            userUin = userUin,
            userUid = userUid,
            isSet = isSet,
        ),
    )

    is ProtocolEvent.GroupEssenceMessageChanged -> JsProtocolEvent(
        type = "groupEssenceMessageChanged",
        groupEssenceMessageChanged = JsGroupEssenceMessageChangedEvent(
            groupUin = groupUin,
            sequence = sequence,
            isSet = isSet,
            operatorUin = operatorUin,
            senderUin = senderUin,
        ),
    )

    is ProtocolEvent.GroupMemberIncreased -> JsProtocolEvent(
        type = "groupMemberIncreased",
        groupMemberIncreased = JsGroupMemberIncreasedEvent(
            groupUin = groupUin,
            userUin = userUin,
            userUid = userUid,
            operatorUin = operatorUin,
            operatorUid = operatorUid,
            invitorUin = invitorUin,
            invitorUid = invitorUid,
        ),
    )

    is ProtocolEvent.GroupMemberDecreased -> JsProtocolEvent(
        type = "groupMemberDecreased",
        groupMemberDecreased = JsGroupMemberDecreasedEvent(
            groupUin = groupUin,
            userUin = userUin,
            userUid = userUid,
            operatorUin = operatorUin,
            operatorUid = operatorUid,
        ),
    )

    is ProtocolEvent.GroupDisbanded -> JsProtocolEvent(
        type = "groupDisbanded",
        groupDisbanded = JsGroupDisbandedEvent(
            groupUin = groupUin,
            operatorUin = operatorUin,
            operatorUid = operatorUid,
        ),
    )

    is ProtocolEvent.GroupNameChanged -> JsProtocolEvent(
        type = "groupNameChanged",
        groupNameChanged = JsGroupNameChangedEvent(
            groupUin = groupUin,
            name = name,
            operatorUin = operatorUin,
            operatorUid = operatorUid,
        ),
    )

    is ProtocolEvent.GroupMuted -> JsProtocolEvent(
        type = "groupMuted",
        groupMuted = JsGroupMutedEvent(
            groupUin = groupUin,
            userUin = userUin,
            userUid = userUid,
            operatorUin = operatorUin,
            operatorUid = operatorUid,
            durationSeconds = durationSeconds,
        ),
    )

    is ProtocolEvent.GroupWholeMuted -> JsProtocolEvent(
        type = "groupWholeMuted",
        groupWholeMuted = JsGroupWholeMutedEvent(
            groupUin = groupUin,
            operatorUin = operatorUin,
            operatorUid = operatorUid,
            isMute = isMute,
        ),
    )

    is ProtocolEvent.GroupNudge -> JsProtocolEvent(
        type = "groupNudge",
        groupNudge = JsGroupNudgeEvent(
            groupUin = groupUin,
            senderUin = senderUin,
            receiverUin = receiverUin,
            displayAction = displayAction,
            displaySuffix = displaySuffix,
            displayActionImgUrl = displayActionImgUrl,
        ),
    )

    is ProtocolEvent.GroupReactionChanged -> JsProtocolEvent(
        type = "groupReactionChanged",
        groupReactionChanged = JsGroupReactionChangedEvent(
            groupUin = groupUin,
            sequence = sequence,
            userUin = userUin,
            userUid = userUid,
            code = code,
            count = count,
            isAdd = isAdd,
            reactionType = reactionType,
        ),
    )

    is ProtocolEvent.GroupSpecialTitleGranted -> JsProtocolEvent(
        type = "groupSpecialTitleGranted",
        groupSpecialTitleGranted = JsGroupSpecialTitleGrantedEvent(
            groupUin = groupUin,
            userUin = userUin,
            specialTitle = specialTitle,
        ),
    )

    is ProtocolEvent.GroupMsgMaskChanged -> JsProtocolEvent(
        type = "groupMsgMaskChanged",
        groupMsgMaskChanged = JsGroupMsgMaskChangedEvent(
            groupUin = groupUin,
            msgMask = msgMask?.toJs(),
        ),
    )

    is ProtocolEvent.GroupJoinRequestPush -> JsProtocolEvent(
        type = "groupJoinRequestPush",
        groupJoinRequestPush = JsGroupJoinRequestPushEvent(
            groupUin = groupUin,
            memberUid = memberUid,
            memberUin = memberUin,
            comment = comment,
        ),
    )

    is ProtocolEvent.GroupInvitedJoinRequestPush -> JsProtocolEvent(
        type = "groupInvitedJoinRequestPush",
        groupInvitedJoinRequestPush = JsGroupInvitedJoinRequestPushEvent(
            groupUin = groupUin,
            invitorUid = invitorUid,
            invitorUin = invitorUin,
            targetUid = targetUid,
            targetUin = targetUin,
        ),
    )

    is ProtocolEvent.GroupInvitationPush -> JsProtocolEvent(
        type = "groupInvitationPush",
        groupInvitationPush = JsGroupInvitationPushEvent(
            groupUin = groupUin,
            invitorUid = invitorUid,
            invitorUin = invitorUin,
            invitationSeq = invitationSeq,
        ),
    )
}
