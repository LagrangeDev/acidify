package org.ntqqrev.acidify

import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.http.*
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.ntqqrev.acidify.common.MediaSource
import org.ntqqrev.acidify.common.MediaSource.Companion.toMediaSource
import org.ntqqrev.acidify.exception.WebApiException
import org.ntqqrev.acidify.internal.json.*
import org.ntqqrev.acidify.internal.service.group.*
import org.ntqqrev.acidify.internal.util.MediaSourceMetadata
import org.ntqqrev.acidify.internal.util.unescapeHttp
import org.ntqqrev.acidify.message.BotEssenceMessageResult
import org.ntqqrev.acidify.message.ImageFormat
import org.ntqqrev.acidify.message.internal.toBotEssenceMessage
import org.ntqqrev.acidify.struct.BotGroupAnnouncement
import org.ntqqrev.acidify.struct.BotGroupMessageReactionUser
import org.ntqqrev.acidify.struct.BotGroupNotification
import org.ntqqrev.acidify.struct.GroupMsgMask
import org.ntqqrev.acidify.struct.internal.parseNotification

/**
 * 设置群名称
 * @param groupUin 群号
 * @param groupName 新的群名称
 */
suspend fun AbstractBot.setGroupName(
    groupUin: Long,
    groupName: String
) = client.callService(
    SetGroupName,
    SetGroupName.Req(groupUin, groupName)
)

/**
 * 设置群头像
 * @param groupUin 群号
 * @param imageSource 群头像数据源
 */
suspend fun AbstractBot.setGroupAvatar(
    groupUin: Long,
    imageSource: MediaSource
) {
    val metadata = MediaSourceMetadata.from(imageSource)
    client.highwayContext.uploadGroupAvatar(groupUin, imageSource, metadata.md5)
}

/**
 * 设置群头像
 * @param groupUin 群号
 * @param imageData 图片数据（字节数组）
 */
suspend fun AbstractBot.setGroupAvatar(
    groupUin: Long,
    imageData: ByteArray
) = setGroupAvatar(groupUin, imageData.toMediaSource())

/**
 * 设置群消息屏蔽状态
 * @param groupUin 群号
 * @param msgMask 新的群消息屏蔽设置
 */
suspend fun AbstractBot.setGroupMsgMask(
    groupUin: Long,
    msgMask: GroupMsgMask
) {
    client.callService(
        SetGroupMsgMask,
        SetGroupMsgMask.Req(groupUin, msgMask)
    )
    groupCache.getCached(groupUin)?.let { it.updateBinding(it.data.copy(msgMask = msgMask)) }
}

/**
 * 设置群成员的群名片
 * @param groupUin 群号
 * @param memberUin 成员 QQ 号
 * @param card 新的群名片
 */
suspend fun AbstractBot.setGroupMemberCard(
    groupUin: Long,
    memberUin: Long,
    card: String
) = client.callService(
    SetMemberCard,
    SetMemberCard.Req(
        groupUin = groupUin,
        memberUid = getUidByUin(memberUin, groupUin),
        card = card
    )
)

/**
 * 设置群成员的专属头衔
 * @param groupUin 群号
 * @param memberUin 成员 QQ 号
 * @param specialTitle 专属头衔内容，长度不能超过 18 个字节（通常为 6 个汉字或 18 个英文字符）
 */
suspend fun AbstractBot.setGroupMemberSpecialTitle(
    groupUin: Long,
    memberUin: Long,
    specialTitle: String
) = client.callService(
    SetMemberTitle,
    SetMemberTitle.Req(
        groupUin = groupUin,
        memberUid = getUidByUin(memberUin, groupUin),
        specialTitle = specialTitle.takeIf {
            it.encodeToByteArray().size <= 18
        } ?: throw IllegalArgumentException("专属头衔长度不能超过 18 个字节")
    )
)

/**
 * 设置群管理员
 * @param groupUin 群号
 * @param memberUin 成员 QQ 号
 * @param isAdmin 是否设置为管理员，`false` 表示取消管理员
 */
suspend fun AbstractBot.setGroupMemberAdmin(
    groupUin: Long,
    memberUin: Long,
    isAdmin: Boolean
) = client.callService(
    SetMemberAdmin,
    SetMemberAdmin.Req(
        groupUin = groupUin,
        memberUid = getUidByUin(memberUin, groupUin),
        isAdmin = isAdmin
    )
)

/**
 * 设置群成员禁言
 * @param groupUin 群号
 * @param memberUin 成员 QQ 号
 * @param duration 禁言时长（秒），设为 `0` 表示取消禁言
 */
suspend fun AbstractBot.setGroupMemberMute(
    groupUin: Long,
    memberUin: Long,
    duration: Int
) = client.callService(
    SetMemberMute,
    SetMemberMute.Req(
        groupUin = groupUin,
        memberUid = getUidByUin(memberUin, groupUin),
        duration = duration
    )
)

/**
 * 设置群全员禁言
 * @param groupUin 群号
 * @param isMute 是否开启全员禁言，`false` 表示取消全员禁言
 */
suspend fun AbstractBot.setGroupWholeMute(
    groupUin: Long,
    isMute: Boolean
) = client.callService(
    SetGroupWholeMute,
    SetGroupWholeMute.Req(
        groupUin = groupUin,
        isMute = isMute
    )
)

/**
 * 踢出群成员
 * @param groupUin 群号
 * @param memberUin 成员 QQ 号
 * @param rejectAddRequest 是否拒绝再次加群申请
 * @param reason 踢出原因（可选）
 */
suspend fun AbstractBot.kickGroupMember(
    groupUin: Long,
    memberUin: Long,
    rejectAddRequest: Boolean = false,
    reason: String = ""
) = client.callService(
    KickMember,
    KickMember.Req(
        groupUin = groupUin,
        memberUid = getUidByUin(memberUin, groupUin),
        rejectAddRequest = rejectAddRequest,
        reason = reason
    )
)

/**
 * 获取群公告列表
 * @param groupUin 群号
 * @return 群公告列表
 */
suspend fun AbstractBot.getGroupAnnouncements(groupUin: Long): List<BotGroupAnnouncement> {
    val allFeeds = mutableListOf<GroupAnnounceFeed>()
    var instFeeds: List<GroupAnnounceFeed>? = null
    val visitedCursors = mutableSetOf<Int>()
    var startIndex = -1

    while (visitedCursors.add(startIndex)) {
        val response = httpClient.post("https://web.qun.qq.com/cgi-bin/announce/list_announce") {
            withBkn()
            withCookies("qun.qq.com")
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("qid", groupUin.toString())
                        append("ft", "23")
                        append("s", startIndex.toString())
                        append("n", "20")
                        append("ni", if (instFeeds == null) "1" else "0")
                        append("i", "1")
                    }
                )
            )
        }

        if (!response.status.isSuccess()) {
            throw WebApiException("获取群公告失败", response.status.value)
        }

        val announceResp = response.body<GroupAnnounceResponse>()
        if (announceResp.errorCode != 0) {
            throw WebApiException(
                announceResp.errorMessage.ifEmpty { "获取群公告失败" },
                announceResp.errorCode
            )
        }

        if (instFeeds == null) {
            instFeeds = announceResp.inst
        }
        allFeeds += announceResp.feeds

        val nextIndex = announceResp.nextIndex
        if (nextIndex <= 0 || announceResp.feeds.isEmpty()) {
            break
        }
        startIndex = nextIndex
    }

    return (allFeeds + (instFeeds ?: emptyList()))
        .distinctBy { it.noticeId }
        .sortedWith(
            compareByDescending<GroupAnnounceFeed> { it.pinned != 0 }
                .thenByDescending { it.publishTime }
        )
        .map { feed ->
            BotGroupAnnouncement(
                groupUin = groupUin,
                announcementId = feed.noticeId,
                senderId = feed.senderId,
                time = feed.publishTime,
                content = feed.message.text.unescapeHttp(),
                imageUrl = feed.message.images.firstOrNull()?.let {
                    "https://gdynamic.qpic.cn/gdynamic/${it.id}/0"
                },
                showEditCard = feed.settings.showEditCard == 1,
                showTipWindow = feed.settings.tipWindowType == 1,
                confirmRequired = feed.settings.confirmRequired == 1,
                isPinned = feed.pinned != 0,
                showToNewMember = feed.type == 20,
            )
        }
}

/**
 * 发送群公告。
 *
 * 可选图片参数改为 [MediaSource]，以便与其他媒体上传接口保持一致。
 * 若提供 [imageSource]，则必须同时提供 [imageFormat]。
 * 当前群公告图片上传最终仍会走表单上传，因此内部会在发送前一次性读取图片内容。
 *
 * @param groupUin 群号
 * @param content 公告内容
 * @param imageSource 公告图片数据源，可为 `null`
 * @param imageFormat 公告图片格式；当 [imageSource] 不为 `null` 时必填
 * @param showEditCard 是否显示编辑名片提示
 * @param showTipWindow 是否显示提示窗口
 * @param confirmRequired 是否需要确认
 * @param isPinned 是否置顶
 * @return 公告 ID
 */
suspend fun AbstractBot.sendGroupAnnouncement(
    groupUin: Long,
    content: String,
    imageSource: MediaSource?,
    imageFormat: ImageFormat? = null,
    showEditCard: Boolean = false,
    showTipWindow: Boolean = true,
    confirmRequired: Boolean = true,
    isPinned: Boolean = false,
): String {
    val announceImage = if (imageSource != null) {
        requireNotNull(imageFormat) { "imageFormat is required when imageData is provided" }
        uploadGroupAnnouncementImage(imageSource.readByteArrayAsync(), imageFormat)
    } else {
        null
    }

    val bkn = getCsrfToken()
    val response = httpClient.post("https://web.qun.qq.com/cgi-bin/announce/add_qun_notice") {
        withBkn()
        withCookies("qun.qq.com")
        userAgent("Dalvik/2.1.0 (Linux; U; Android 7.1.2; PCRT00 Build/N2G48H)")
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(
            FormDataContent(
                Parameters.build {
                    append("qid", groupUin.toString())
                    append("bkn", bkn.toString())
                    append("text", content)
                    append("pinned", if (isPinned) "1" else "0")
                    append("type", "1")
                    announceImage?.let {
                        append("pic", it.id)
                        append("imgWidth", it.width)
                        append("imgHeight", it.height)
                    }
                    append(
                        "settings",
                        Json.encodeToString(
                            buildJsonObject {
                                put("is_show_edit_card", if (showEditCard) 1 else 0)
                                put("tip_window_type", if (showTipWindow) 1 else 0)
                                put("confirm_required", if (confirmRequired) 1 else 0)
                            }
                        )
                    )
                }
            )
        )
    }

    if (!response.status.isSuccess()) {
        throw WebApiException("发送群公告失败", response.status.value)
    }

    val sendResp = response.body<GroupAnnounceSendResponse>()
    return sendResp.noticeId
}

/**
 * 发送群公告
 * @param groupUin 群号
 * @param content 公告内容
 * @param imageData 公告图片完整字节数据，可为 `null`
 * @param imageFormat 公告图片格式；当 [imageData] 不为 `null` 时必填
 * @param showEditCard 是否显示编辑名片提示
 * @param showTipWindow 是否显示提示窗口
 * @param confirmRequired 是否需要确认
 * @param isPinned 是否置顶
 * @return 公告 ID
 */
suspend fun AbstractBot.sendGroupAnnouncement(
    groupUin: Long,
    content: String,
    imageData: ByteArray? = null,
    imageFormat: ImageFormat? = null,
    showEditCard: Boolean = false,
    showTipWindow: Boolean = true,
    confirmRequired: Boolean = true,
    isPinned: Boolean = false,
): String = sendGroupAnnouncement(
    groupUin = groupUin,
    content = content,
    imageSource = imageData?.toMediaSource(),
    imageFormat = imageFormat,
    showEditCard = showEditCard,
    showTipWindow = showTipWindow,
    confirmRequired = confirmRequired,
    isPinned = isPinned,
)

private suspend fun AbstractBot.uploadGroupAnnouncementImage(
    imageData: ByteArray,
    imageFormat: ImageFormat
): GroupAnnounceFeed.Message.Image {
    val response = httpClient.post("https://web.qun.qq.com/cgi-bin/announce/upload_img") {
        withBkn()
        withCookies("qun.qq.com")
        setBody(
            MultiPartFormDataContent(
                formData {
                    append("bkn", getCsrfToken().toString())
                    append("source", "troopNotice")
                    append("m", "0")
                    append(
                        "pic_up",
                        imageData,
                        Headers.build {
                            append(
                                HttpHeaders.ContentDisposition,
                                "filename=\"group-announcement.${imageFormat.ext}\""
                            )
                            append(HttpHeaders.ContentType, imageFormat.toContentType().toString())
                        }
                    )
                }
            )
        )
    }

    if (!response.status.isSuccess()) {
        throw WebApiException("上传群公告图片失败", response.status.value)
    }

    val uploadResp = response.body<GroupAnnounceUploadResponse>()
    if (uploadResp.errorCode != 0) {
        throw WebApiException("上传群公告图片失败", uploadResp.errorCode)
    }

    return Json.decodeFromString(uploadResp.imageInfo.unescapeHttp())
}

private fun ImageFormat.toContentType() = when (this) {
    ImageFormat.PNG -> ContentType.Image.PNG
    ImageFormat.GIF -> ContentType.Image.GIF
    ImageFormat.JPEG -> ContentType.Image.JPEG
    ImageFormat.BMP -> ContentType.Image.Any
    ImageFormat.WEBP -> ContentType.parse("image/webp")
    ImageFormat.TIFF -> ContentType.parse("image/tiff")
}

/**
 * 删除群公告
 * @param groupUin 群号
 * @param announcementId 公告 ID
 */
suspend fun AbstractBot.deleteGroupAnnouncement(
    groupUin: Long,
    announcementId: String
) {
    val response = httpClient.get("https://web.qun.qq.com/cgi-bin/announce/del_feed") {
        withBkn()
        parameter("fid", announcementId)
        parameter("qid", groupUin)
        parameter("ft", 23)
        parameter("op", 1)
        withCookies("qun.qq.com")
    }

    if (!response.status.isSuccess()) {
        throw WebApiException("删除群公告失败", response.status.value)
    }
}

/**
 * 获取群精华消息列表
 * @param groupUin 群号
 * @param pageIndex 页码索引
 * @param pageSize 每页包含的精华消息数量
 * @return 精华消息列表
 */
suspend fun AbstractBot.getGroupEssenceMessages(
    groupUin: Long,
    pageIndex: Int,
    pageSize: Int
): BotEssenceMessageResult {
    val response = httpClient.get("https://qun.qq.com/cgi-bin/group_digest/digest_list") {
        withBkn()
        parameter("random", 7800)
        parameter("X-CROSS-ORIGIN", "fetch")
        parameter("group_code", groupUin)
        parameter("page_start", pageIndex)
        parameter("page_limit", pageSize)
        withCookies("qun.qq.com")
    }

    if (!response.status.isSuccess()) {
        throw WebApiException("获取群精华消息失败", response.status.value)
    }

    val essenceResp = response.body<GroupEssenceResponse>()
    val msgList = essenceResp.data.msgList ?: emptyList()

    return BotEssenceMessageResult(
        messages = msgList.mapNotNull { it.toBotEssenceMessage(groupUin) },
        isEnd = essenceResp.data.isEnd
    )
}

/**
 * 设置群精华消息
 * @param groupUin 群号
 * @param sequence 消息序列号
 * @param isSet 是否设置为精华消息，`false` 表示取消精华
 */
suspend fun AbstractBot.setGroupEssenceMessage(
    groupUin: Long,
    sequence: Long,
    isSet: Boolean
) {
    val random = getGroupHistoryMessages(groupUin, 1, sequence)
        .messages
        .firstOrNull()
        ?.random
        ?: throw IllegalStateException("消息不存在，无法获取 random 字段")
    client.callService(
        if (isSet) SetGroupEssenceMessage.Set else SetGroupEssenceMessage.Unset,
        SetGroupEssenceMessage.Req(groupUin, sequence, random)
    )
}

/**
 * 退出群聊
 * @param groupUin 群号
 */
suspend fun AbstractBot.quitGroup(groupUin: Long) = client.callService(
    QuitGroup,
    QuitGroup.Req(groupUin)
)

/**
 * 获取群消息中某个表情回应的用户列表
 * @param groupUin 群号
 * @param sequence 消息序列号
 * @param code 表情代码（QQ 表情 ID 或系统 Emoji 码点字符串）
 * @param type 表情的类型，分为 `1`（QQ 表情）和 `2`（系统 Emoji）两种
 * @return 添加该表情回应的用户列表
 */
suspend fun AbstractBot.getGroupMessageReactionUsers(
    groupUin: Long,
    sequence: Long,
    code: String,
    type: Int = 1,
): List<BotGroupMessageReactionUser> {
    require(code.isNotEmpty()) { "code 不能为空" }
    var cookie: String? = null
    val users = mutableListOf<BotGroupMessageReactionUser>()
    val seenUins = mutableSetOf<Long>()
    while (true) {
        val resp = client.callService(
            FetchGroupMessageReactionUsers,
            FetchGroupMessageReactionUsers.Req(
                groupUin = groupUin,
                sequence = sequence,
                code = code,
                type = type,
                cookie = cookie,
            )
        )
        for (user in resp.users) {
            if (seenUins.add(user.uin)) {
                users.add(user)
            }
        }
        val nextCookie = resp.cookie
        if (resp.isEnd || nextCookie == null || nextCookie == cookie) {
            break
        }
        cookie = nextCookie
    }
    return users
}

/**
 * 发送群消息表情回应
 * @param groupUin 群号
 * @param sequence 消息序列号
 * @param code 表情代码
 * @param type 表情的类型，分为 `1`（QQ 表情）和 `2`（系统 Emoji）两种
 * @param isAdd 是否添加表情回应，`false` 表示取消回应
 */
suspend fun AbstractBot.setGroupMessageReaction(
    groupUin: Long,
    sequence: Long,
    code: String,
    type: Int = 1,
    isAdd: Boolean = true
) = client.callService(
    if (isAdd) SetGroupMessageReaction.Add else SetGroupMessageReaction.Remove,
    SetGroupMessageReaction.Req(
        groupUin = groupUin,
        sequence = sequence,
        code = code,
        type = type,
    )
)

/**
 * 发送群戳一戳
 * @param groupUin 群号
 * @param targetUin 被戳的成员 QQ 号
 */
suspend fun AbstractBot.sendGroupNudge(
    groupUin: Long,
    targetUin: Long
) = client.callService(
    SendGroupNudge,
    SendGroupNudge.Req(groupUin, targetUin)
)

/**
 * 获取群通知列表
 * @param startSequence 起始通知序列号，为 null 则从最新通知开始获取
 * @param isFiltered 是否只获取被过滤的通知（风险账号发起）
 * @param count 获取的最大通知数量
 * @return 群通知列表和下一页起始序列号
 */
suspend fun AbstractBot.getGroupNotifications(
    startSequence: Long? = null,
    isFiltered: Boolean = false,
    count: Int = 20
): Pair<List<BotGroupNotification>, Long?> {
    val resp = client.callService(
        if (isFiltered) FetchGroupNotifications.Filtered else FetchGroupNotifications.Normal,
        FetchGroupNotifications.Req(startSequence ?: 0, count)
    )
    val notifications = resp.notifications.map {
        async { runCatching { parseNotification(it, isFiltered) } }
    }.awaitAll().mapNotNull { it.getOrNull() }
    return notifications to resp.nextSequence.takeIf { it != 0L }
}

/**
 * 处理群请求（同意/拒绝）
 * @param groupUin 群号
 * @param sequence 通知序列号
 * @param eventType 事件类型（1=入群请求, 22=邀请他人入群）
 * @param accept 是否同意（true=同意, false=拒绝）
 * @param isFiltered 是否是被过滤的请求
 * @param reason 拒绝理由（仅在拒绝时使用）
 */
suspend fun AbstractBot.setGroupRequest(
    groupUin: Long,
    sequence: Long,
    eventType: Int,
    accept: Boolean,
    isFiltered: Boolean = false,
    reason: String = ""
) {
    client.callService(
        if (isFiltered) SetGroupRequest.Filtered else SetGroupRequest.Normal,
        SetGroupRequest.Req(
            groupUin = groupUin,
            sequence = sequence,
            eventType = eventType,
            accept = if (accept) 1 else 2,
            reason = reason
        )
    )
}

/**
 * 处理群邀请（他人邀请自己入群）
 * @param groupUin 群号
 * @param invitationSeq 邀请序列号
 * @param accept 是否同意
 */
suspend fun AbstractBot.setGroupInvitation(
    groupUin: Long,
    invitationSeq: Long,
    accept: Boolean
) {
    client.callService(
        SetGroupRequest.Normal,
        SetGroupRequest.Req(
            groupUin = groupUin,
            sequence = invitationSeq,
            eventType = 2,
            accept = if (accept) 1 else 2,
            reason = ""
        )
    )
}
