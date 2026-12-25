package org.ntqqrev.acidify.milky.transform

import org.ntqqrev.acidify.bot.entity.BotFriend
import org.ntqqrev.acidify.bot.entity.BotGroup
import org.ntqqrev.acidify.bot.entity.BotGroupMember
import org.ntqqrev.acidify.milky.api.MilkyApiException
import org.ntqqrev.acidify.model.*
import org.ntqqrev.acidify.model.file.GroupFileEntry
import org.ntqqrev.acidify.model.file.GroupFolderEntry
import org.ntqqrev.milky.*
import org.ntqqrev.milky.FriendRequest
import org.ntqqrev.milky.GroupNotification
import org.ntqqrev.acidify.model.FriendRequest as BotFriendRequest
import org.ntqqrev.acidify.model.GroupNotification as BotGroupNotification

internal fun BotFriend.toMilkyEntity(): FriendEntity = FriendEntity(
    userId = uin,
    nickname = nickname,
    sex = gender.toMilkyString(),
    qid = qid,
    remark = remark,
    category = FriendCategoryEntity(
        categoryId = categoryId,
        categoryName = categoryName,
    ),
    isDoNotDisturb = isDoNotDisturb,
)

internal fun BotGroup.toMilkyEntity(): GroupEntity = GroupEntity(
    groupId = uin,
    groupName = name,
    memberCount = memberCount,
    maxMemberCount = capacity,
    remark = remark,
    createdTime = createdAt,
    description = description,
    question = question,
    announcement = announcementPreview,
    messageReceiveType = msgMask.toMilkyString(),
)

internal fun BotGroupMember.toMilkyEntity(): GroupMemberEntity = GroupMemberEntity(
    userId = uin,
    nickname = nickname,
    sex = "unknown",
    groupId = group.uin,
    card = card,
    title = specialTitle,
    level = level,
    role = role.toMilkyString(),
    joinTime = joinedAt,
    lastSentTime = lastSpokeAt,
    shutUpEndTime = mutedUntil,
)

internal fun UserInfo.toMilkyOutput(): GetUserProfileOutput = GetUserProfileOutput(
    nickname = nickname,
    qid = qid,
    age = age,
    sex = gender.toMilkyString(),
    remark = remark,
    bio = bio,
    level = level,
    country = country,
    city = city,
    school = school,
)

internal fun UserGender.toMilkyString(): String = when (this) {
    UserGender.MALE -> "male"
    UserGender.FEMALE -> "female"
    else -> "unknown"
}

internal fun GroupMemberRole.toMilkyString(): String = when (this) {
    GroupMemberRole.OWNER -> "owner"
    GroupMemberRole.ADMIN -> "admin"
    GroupMemberRole.MEMBER -> "member"
}

internal fun GroupFileEntry.toMilkyEntity(groupId: Long): GroupFileEntity = GroupFileEntity(
    groupId = groupId,
    fileId = fileId,
    fileName = fileName,
    parentFolderId = parentFolderId,
    fileSize = fileSize,
    uploadedTime = uploadedTime,
    expireTime = expireTime,
    uploaderId = uploaderUin,
    downloadedTimes = downloadedTimes,
)

internal fun GroupFolderEntry.toMilkyEntity(groupId: Long): GroupFolderEntity = GroupFolderEntity(
    groupId = groupId,
    folderId = folderId,
    parentFolderId = parentFolderId,
    folderName = folderName,
    createdTime = createTime,
    lastModifiedTime = modifiedTime,
    creatorId = creatorUin,
    fileCount = totalFileCount,
)

internal fun BotFriendRequest.toMilkyEntity(): FriendRequest = FriendRequest(
    time = time,
    initiatorId = initiatorUin,
    initiatorUid = initiatorUid,
    targetUserId = targetUserUin,
    targetUserUid = targetUserUid,
    state = state.toMilkyString(),
    comment = comment,
    via = via,
    isFiltered = isFiltered,
)

internal fun BotGroupNotification.toMilkyEntity(): GroupNotification? = when (this) {
    is BotGroupNotification.JoinRequest -> GroupNotification.JoinRequest(
        groupId = groupUin,
        notificationSeq = notificationSeq,
        isFiltered = isFiltered,
        initiatorId = initiatorUin,
        state = state.toMilkyString(),
        operatorId = operatorUin,
        comment = comment,
    )

    is BotGroupNotification.AdminChange -> GroupNotification.AdminChange(
        groupId = groupUin,
        notificationSeq = notificationSeq,
        targetUserId = targetUserUin,
        isSet = isSet,
        operatorId = operatorUin,
    )

    is BotGroupNotification.Kick -> GroupNotification.Kick(
        groupId = groupUin,
        notificationSeq = notificationSeq,
        targetUserId = targetUserUin,
        operatorId = operatorUin,
    )

    is BotGroupNotification.Quit -> GroupNotification.Quit(
        groupId = groupUin,
        notificationSeq = notificationSeq,
        targetUserId = targetUserUin,
    )

    is BotGroupNotification.InvitedJoinRequest -> GroupNotification.InvitedJoinRequest(
        groupId = groupUin,
        notificationSeq = notificationSeq,
        initiatorId = initiatorUin,
        targetUserId = targetUserUin,
        state = state.toMilkyString(),
        operatorId = operatorUin,
    )

    is BotGroupNotification.Invitation,
    is BotGroupNotification.Disband,
    is BotGroupNotification.Transfer,
    is BotGroupNotification.InvitationRefused,
    is BotGroupNotification.JoinRequestRefused,
    is BotGroupNotification.Joined,
        -> null
}

internal fun RequestState.toMilkyString(): String = when (this) {
    RequestState.PENDING -> "pending"
    RequestState.ACCEPTED -> "accepted"
    RequestState.REJECTED -> "rejected"
    else -> "ignored"
}

internal fun Peer.toMilkyScene(): String = when (this) {
    is Peer.Friend -> "friend"
    is Peer.Group -> "group"
    is Peer.Temp -> "temp"
}

internal fun String.toEventType(): Int = when (this) {
    "join_request" -> 1
    "invited_join_request" -> 22
    else -> throw IllegalArgumentException("Unknown notification type: $this")
}

internal fun Int.toMilkyReactionType(): String = when (this) {
    1 -> "face"
    2 -> "emoji"
    else -> throw IllegalArgumentException("Unknown reaction type: $this")
}

internal fun String.toIntReactionType(): Int = when (this) {
    "face" -> 1
    "emoji" -> 2
    else -> throw IllegalArgumentException("Unknown reaction type: $this")
}

internal fun GroupMsgMask.toMilkyString(): String = when (this) {
    GroupMsgMask.RECEIVE_AND_NOTIFY -> "receive_and_notify"
    GroupMsgMask.RECEIVE_SILENT -> "receive_silent"
    GroupMsgMask.RECEIVE_FOLDED -> "receive_folded"
    GroupMsgMask.BLOCK -> "block"
}

internal fun String.toGroupMsgMask(): GroupMsgMask = when (this) {
    "receive_and_notify" -> GroupMsgMask.RECEIVE_AND_NOTIFY
    "receive_silent" -> GroupMsgMask.RECEIVE_SILENT
    "receive_folded" -> GroupMsgMask.RECEIVE_FOLDED
    "block" -> GroupMsgMask.BLOCK
    else -> throw MilkyApiException(-400, "Unknown message receive type: $this")
}
