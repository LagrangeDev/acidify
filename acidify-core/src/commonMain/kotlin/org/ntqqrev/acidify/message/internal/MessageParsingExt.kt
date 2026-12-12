package org.ntqqrev.acidify.message.internal

import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import org.ntqqrev.acidify.AbstractBot
import org.ntqqrev.acidify.internal.json.GroupEssenceMsgItem
import org.ntqqrev.acidify.internal.proto.message.CommonMessage
import org.ntqqrev.acidify.internal.proto.message.Elem
import org.ntqqrev.acidify.internal.proto.message.extra.GroupReactionExtra
import org.ntqqrev.acidify.internal.proto.message.extra.InlineKeyboardExtra
import org.ntqqrev.acidify.internal.proto.message.extra.PrivateFileExtra
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.message.*
import org.ntqqrev.acidify.message.BotIncomingMessage.ExtraInfo
import org.ntqqrev.acidify.message.BotIncomingMessage.Reaction
import org.ntqqrev.acidify.struct.GroupMemberRole

private class ParsedBody(
    val segments: List<BotIncomingSegment> = emptyList(),
    val extraInfo: ExtraInfo? = null,
    val reactions: List<Reaction> = emptyList(),
    val inlineKeyboard: BotInlineKeyboard? = null,
)

internal fun AbstractBot.parseMessage(raw: CommonMessage): BotIncomingMessage? {
    val contentHead = raw.contentHead
    val draftMsg = buildDraftMessage(raw) ?: return null
    val elems = raw.messageBody.richText.elems
    val body = when {
        contentHead.type != 529 -> ParsedBody(
            segments = buildSegments(elems, draftMsg.scene),
            extraInfo = extractExtraInfo(elems),
            reactions = extractReactions(elems),
            inlineKeyboard = extractInlineKeyboard(elems),
        )

        contentHead.c2CCommand != 4 -> return null

        else -> {
            val file = parseOfflineFileSegment(raw.messageBody.msgContent) ?: return null
            ParsedBody(segments = listOf(file))
        }
    }
    if (body.segments.isEmpty() && body.inlineKeyboard == null) {
        return null
    }
    return draftMsg.copy(
        segments = body.segments,
        extraInfo = body.extraInfo,
        reactions = body.reactions,
        inlineKeyboard = body.inlineKeyboard,
    ).apply { this.raw = raw }
}

private fun AbstractBot.buildDraftMessage(raw: CommonMessage): BotIncomingMessage? {
    val routingHead = raw.routingHead
    val contentHead = raw.contentHead

    return when (contentHead.type) {
        166, 208, 529 -> {
            val isSelfSend = routingHead.fromUin == this.uin
            BotIncomingMessage(
                scene = MessageScene.FRIEND,
                peerUin = if (isSelfSend) routingHead.toUin else routingHead.fromUin,
                peerUid = if (isSelfSend) routingHead.toUid else routingHead.fromUid,
                sequence = contentHead.clientSequence,
                timestamp = contentHead.time,
                senderUin = routingHead.fromUin,
                senderUid = routingHead.fromUid,
                clientSequence = contentHead.sequence, // weird
                random = contentHead.random,
                messageUid = contentHead.msgUid,
                segments = emptyList(),
            )
        }

        82 -> BotIncomingMessage(
            scene = MessageScene.GROUP,
            peerUin = routingHead.group?.groupCode ?: 0L,
            peerUid = routingHead.toUid,
            sequence = contentHead.sequence,
            timestamp = contentHead.time,
            senderUin = routingHead.fromUin,
            senderUid = routingHead.fromUid,
            clientSequence = contentHead.clientSequence,
            random = contentHead.random,
            messageUid = contentHead.msgUid,
            segments = emptyList(),
        )

        else -> null
    }
}

internal fun AbstractBot.buildSegments(
    elems: List<Elem>,
    scene: MessageScene,
    forwardOuterResId: String? = null,
    forwardAvailableFileNames: Set<String> = emptySet(),
): List<BotIncomingSegment> {
    val segments = mutableListOf<BotIncomingSegment>()
    val ctx = MessageParsingContext(
        scene = scene,
        elems = elems,
        bot = this,
        forwardOuterResId = forwardOuterResId,
        forwardAvailableFileNames = forwardAvailableFileNames,
    )

    while (ctx.hasNext()) {
        var matched = false
        for (factory in IncomingSegmentFactory.factories) {
            val segment = factory.tryParse(ctx) ?: continue
            segments += segment
            matched = true
            break
        }
        if (!matched) {
            ctx.skip()
        }
    }

    return segments
}

private fun extractExtraInfo(elems: List<Elem>): ExtraInfo? {
    val extra = elems.firstNotNullOfOrNull { it.extraInfo } ?: return null
    val role = when {
        extra.flags and 0b01000 > 0 -> GroupMemberRole.OWNER
        extra.flags and 0b10000 > 0 -> GroupMemberRole.ADMIN
        else -> GroupMemberRole.MEMBER
    }
    val level = elems.firstNotNullOfOrNull { it.generalFlags }?.pbReserve?.levelInfo?.level ?: 0
    return ExtraInfo(
        nick = extra.nick,
        groupCard = extra.groupCard,
        role = role,
        specialTitle = extra.senderTitle,
        level = level,
    )
}

private fun extractReactions(elems: List<Elem>): List<Reaction> {
    return elems.mapNotNull { it.commonElem }
        .filter { it.serviceType == 38 && it.pbElem.isNotEmpty() }
        .flatMap { common ->
            runCatching { common.pbElem.pbDecode<GroupReactionExtra>() }
                .getOrNull()
                ?.body
                ?.faceInfos
                .orEmpty()
        }
        .mapNotNull { info ->
            if (info.faceId.isEmpty() || info.count <= 0) return@mapNotNull null
            Reaction(
                faceId = info.faceId,
                type = info.type,
                count = info.count,
                isAdded = info.isAdded != 0,
            )
        }
}

private fun extractInlineKeyboard(elems: List<Elem>): BotInlineKeyboard? {
    val content = elems.mapNotNull { it.commonElem }
        .filter { it.serviceType == 46 && it.pbElem.isNotEmpty() }
        .firstNotNullOfOrNull { common ->
            runCatching { common.pbElem.pbDecode<InlineKeyboardExtra>() }
                .getOrNull()
                ?.content
        }
        ?: return null
    val rows = content.rows.mapNotNull { row ->
        val buttons = row.buttons.map { button ->
            val action = button.action
            val modal = action.modal?.takeIf {
                it.content.isNotEmpty() || it.confirmText.isNotEmpty() || it.cancelText.isNotEmpty()
            }?.let {
                BotInlineKeyboard.Modal(
                    content = it.content,
                    confirmText = it.confirmText,
                    cancelText = it.cancelText,
                )
            }
            BotInlineKeyboard.Button(
                id = button.id,
                label = button.renderData.label,
                visitedLabel = button.renderData.visitedLabel,
                style = button.renderData.style,
                action = BotInlineKeyboard.Action(
                    type = action.type,
                    data = action.data,
                    unsupportTips = action.unsupportTips,
                    permission = BotInlineKeyboard.Permission(
                        type = action.permission.type,
                        specifyRoleIds = action.permission.specifyRoleIds,
                        specifyUserIds = action.permission.specifyTinyIds,
                    ),
                    isReply = action.reply,
                    enter = action.enter,
                    anchor = action.anchor,
                    clickLimit = action.clickLimit,
                    modal = modal,
                ),
            )
        }
        if (buttons.isEmpty()) null else BotInlineKeyboard.Row(buttons = buttons)
    }
    if (rows.isEmpty()) return null
    return BotInlineKeyboard(
        botAppId = content.botAppId,
        rows = rows,
    )
}

/**
 * 解析离线/私聊文件消息体（`MessageBody.msgContent`，对应 `FileMsgCodec::ParseOfflineFile`）：
 * - 优先解码新版合并转发扩展 `PrivateFileExtra.multiForwardExtra.fileExt`（field 6 -> field 2）；
 * - 若不存在则回退到常规 `PrivateFileExtra.notOnlineFile`（field 1）。
 */
internal fun parseOfflineFileSegment(msgContent: ByteArray): BotIncomingSegment.File? {
    if (msgContent.isEmpty()) return null
    val extra = runCatching { msgContent.pbDecode<PrivateFileExtra>() }.getOrNull()
        ?: return null
    extra.multiForwardExtra?.fileExt?.let { ext ->
        if (ext.fileUuid.isNotEmpty() || ext.fileName.isNotEmpty()) {
            return BotIncomingSegment.File(
                fileId = ext.fileUuid,
                fileName = ext.fileName,
                fileSize = ext.fileSize,
                fileHash = ext.fileSubId.takeIf { it.isNotEmpty() },
            )
        }
    }
    val notOnlineFile = extra.notOnlineFile
    if (notOnlineFile.fileType != 0 && notOnlineFile.fileType != 3) {
        return null
    }
    if (notOnlineFile.fileUuid.isEmpty() && notOnlineFile.fileName.isEmpty()) {
        return null
    }
    return BotIncomingSegment.File(
        fileId = notOnlineFile.fileUuid,
        fileName = notOnlineFile.fileName,
        fileSize = notOnlineFile.fileSize,
        fileHash = notOnlineFile.fileIdCrcMedia.takeIf { it.isNotEmpty() },
    )
}

internal fun AbstractBot.parseForwardedMessage(
    raw: CommonMessage,
    forwardOuterResId: String? = null,
    forwardAvailableFileNames: Set<String> = emptySet(),
): BotForwardedMessage? {
    val routingHead = raw.routingHead
    val contentHead = raw.contentHead
    val senderName = routingHead.commonC2C?.name?.takeIf { it.isNotEmpty() }
        ?: routingHead.group?.groupCard?.takeIf { it.isNotEmpty() }
        ?: "QQ用户"
    val avatarUrl = contentHead.forwardExt?.avatar.orEmpty()
    val message = BotForwardedMessage(
        sequence = contentHead.sequence,
        senderName = senderName,
        avatarUrl = avatarUrl,
        timestamp = contentHead.time,
        segments = emptyList()
    )
    val scene = if (contentHead.type == 82) MessageScene.GROUP else MessageScene.FRIEND
    val offlineFile = if (raw.messageBody.msgContent.isNotEmpty() &&
        (contentHead.type == 529 || raw.messageBody.richText.elems.isEmpty())
    ) {
        parseOfflineFileSegment(raw.messageBody.msgContent)
    } else {
        null
    }
    val segments = if (offlineFile != null) {
        listOf(offlineFile)
    } else {
        buildSegments(
            elems = raw.messageBody.richText.elems,
            scene = scene,
            forwardOuterResId = forwardOuterResId,
            forwardAvailableFileNames = forwardAvailableFileNames,
        )
    }
    if (segments.isEmpty()) {
        return null
    }
    return message.copy(segments = segments)
}

internal fun GroupEssenceMsgItem.toBotEssenceMessage(groupUin: Long) = BotEssenceMessage(
    groupUin = groupUin,
    messageSeq = this.msgSeq,
    messageTime = this.senderTime,
    senderUin = this.senderUin.toLongOrNull() ?: 0L,
    senderName = this.senderNick,
    operatorUin = this.addDigestUin.toLongOrNull() ?: 0L,
    operatorName = this.addDigestNick,
    operationTime = this.addDigestTime,
    segments = this.msgContent.mapNotNull { element ->
        val msgType = element["msg_type"]?.jsonPrimitive?.int ?: return@mapNotNull null
        when (msgType) {
            1 -> BotEssenceSegment.Text(element["text"]?.jsonPrimitive?.content ?: "")
            2 -> BotEssenceSegment.Face(element["face_index"]?.jsonPrimitive?.int ?: 0)
            3 -> BotEssenceSegment.Image(element["image_url"]?.jsonPrimitive?.content ?: "")
            4 -> BotEssenceSegment.Video(element["file_thumbnail_url"]?.jsonPrimitive?.content ?: "")
            else -> null
        }
    }
).takeIf { it.segments.isNotEmpty() }