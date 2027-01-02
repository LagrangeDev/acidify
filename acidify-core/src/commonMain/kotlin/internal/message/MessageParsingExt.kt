package org.ntqqrev.acidify.internal.message

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.proto.message.CommonMessage
import org.ntqqrev.acidify.internal.proto.message.Elem
import org.ntqqrev.acidify.internal.proto.message.Ptt
import org.ntqqrev.acidify.internal.proto.message.extra.GroupReactionExtra
import org.ntqqrev.acidify.internal.proto.message.extra.InlineKeyboardExtra
import org.ntqqrev.acidify.internal.proto.message.extra.PrivateFileExtra
import org.ntqqrev.acidify.internal.proto.message.media.FileInfo
import org.ntqqrev.acidify.internal.proto.message.media.FileType
import org.ntqqrev.acidify.internal.service.message.RecvLongMsg
import org.ntqqrev.acidify.internal.util.decodePttWaveformOrEmpty
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.model.GroupMemberRole
import org.ntqqrev.acidify.model.Peer
import org.ntqqrev.acidify.model.message.*
import org.ntqqrev.acidify.model.message.IncomingMessage.ExtraInfo
import org.ntqqrev.acidify.model.message.IncomingMessage.Reaction

private class ParsedBody(
    val segments: List<IncomingSegment> = emptyList(),
    val extraInfo: ExtraInfo? = null,
    val reactions: List<Reaction> = emptyList(),
    val inlineKeyboard: InlineKeyboard? = null,
)

private suspend fun recordRoutingIdentities(client: AcidifyClient<*>, raw: CommonMessage) {
    val routingHead = raw.routingHead
    val resolver = client.config.identityResolver
    if (routingHead.fromUin > 0L && routingHead.fromUid.isNotEmpty()) {
        resolver.record(routingHead.fromUin, routingHead.fromUid)
    }
    if (routingHead.toUin > 0L && routingHead.toUid.isNotEmpty()) {
        resolver.record(routingHead.toUin, routingHead.toUid)
    }
}

internal suspend fun parseIncomingMessage(
    client: AcidifyClient<*>,
    raw: CommonMessage,
): IncomingMessage? {
    recordRoutingIdentities(client, raw)
    val contentHead = raw.contentHead
    val draftMsg = buildDraftMessage(client, raw) ?: return null
    val elems = raw.messageBody.richText.elems
    val peerUid = when (val peer = draftMsg.peer) {
        is Peer.Friend -> peer.uid ?: raw.routingHead.fromUid.takeIf { it.isNotEmpty() }
        else -> null
    }
    val body = when {
        contentHead.type != 529 -> {
            val parsedSegments = buildSegments(
                client = client,
                elems = elems,
                scene = draftMsg.scene,
                peerUin = draftMsg.peerUin,
                peerUid = peerUid,
            )
            val resolvedSegments = tryExpandLongMsgSegments(
                client = client,
                elems = elems,
                parsedSegments = parsedSegments,
                scene = draftMsg.scene,
                peerUin = draftMsg.peerUin,
                peerUid = peerUid,
            ) ?: parsedSegments
            val segments = if (resolvedSegments.none { it is IncomingSegment.Record }) {
                val legacyRecord = raw.messageBody.richText.ptt?.let {
                    parseLegacyPttSegment(it, draftMsg.scene, elems)
                }
                if (legacyRecord != null) resolvedSegments + legacyRecord else resolvedSegments
            } else {
                resolvedSegments
            }
            ParsedBody(
                segments = segments,
                extraInfo = extractExtraInfo(elems),
                reactions = extractReactions(elems),
                inlineKeyboard = extractInlineKeyboard(elems),
            )
        }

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

private suspend fun buildDraftMessage(
    client: AcidifyClient<*>,
    raw: CommonMessage,
): IncomingMessage? {
    val routingHead = raw.routingHead
    val contentHead = raw.contentHead
    val resolver = client.config.identityResolver

    val senderUin = routingHead.fromUin.takeIf { it > 0L }
        ?: routingHead.fromUid.takeIf { it.isNotEmpty() }?.let { resolver.resolveUin(it) }
        ?: 0L

    return when (contentHead.type) {
        166, 208, 529 -> {
            val isSelfSend = senderUin == client.uin ||
                    (routingHead.fromUid.isNotEmpty() && routingHead.fromUid == client.session.uid)
            val rawPeerUin = if (isSelfSend) routingHead.toUin else senderUin
            val rawPeerUid = if (isSelfSend) routingHead.toUid else routingHead.fromUid
            val peerUin = rawPeerUin.takeIf { it > 0L }
                ?: rawPeerUid.takeIf { it.isNotEmpty() }?.let { resolver.resolveUin(it) }
                ?: 0L
            IncomingMessage(
                peer = Peer.Friend(
                    uin = peerUin,
                    uid = rawPeerUid.ifEmpty { null },
                ),
                sequence = contentHead.clientSequence,
                timestamp = contentHead.time,
                senderUin = senderUin,
                senderUid = routingHead.fromUid,
                clientSequence = contentHead.sequence,
                random = contentHead.random.toInt(),
                messageUid = contentHead.msgUid,
                segments = emptyList(),
            )
        }

        82 -> IncomingMessage(
            peer = Peer.Group(
                uin = routingHead.group?.groupCode ?: 0L,
            ),
            sequence = contentHead.sequence,
            timestamp = contentHead.time,
            senderUin = senderUin,
            senderUid = routingHead.fromUid,
            clientSequence = contentHead.clientSequence,
            random = contentHead.random.toInt(),
            messageUid = contentHead.msgUid,
            segments = emptyList(),
        )

        else -> null
    }
}

private const val LONG_MSG_PLACEHOLDER_TITLE = "标题"
private const val LONG_MSG_PLACEHOLDER_SUMMARY = "点击查看完整消息"

private fun IncomingSegment.Forward.isLongMsgPlaceholder(): Boolean =
    preview.isEmpty() &&
            title == LONG_MSG_PLACEHOLDER_TITLE &&
            summary == LONG_MSG_PLACEHOLDER_SUMMARY

/**
 * Unwraps server-generated LongMsg placeholders back into the real message segments:
 * - Classic truncated long text (`GeneralFlags.longTextFlag == 1`), where inline elements only carry a snippet.
 * - Single-message LongMsg degradation wrappers (`RichMsg`/`com.tencent.multimsg` placeholder cards whose
 *   `SsoRecvLongMsg` payload is stored under `fileName == resId` with a single inner `CommonMessage`).
 *
 * Messages that already carry inline content (e.g. `longTextFlag == 2` alongside inline `CommonElem(48, 20)` images)
 * and genuine multi-message forward bundles are left untouched without issuing extra RPCs.
 */
private suspend fun tryExpandLongMsgSegments(
    client: AcidifyClient<*>,
    elems: List<Elem>,
    parsedSegments: List<IncomingSegment>,
    scene: MessageScene,
    peerUin: Long,
    peerUid: String?,
): List<IncomingSegment>? {
    val generalFlags = elems.firstNotNullOfOrNull { it.generalFlags }
    val longTextFlag = generalFlags?.longTextFlag ?: 0
    val longTextResId = generalFlags?.longTextResId.orEmpty()

    val soleForward = parsedSegments.singleOrNull() as? IncomingSegment.Forward
    val hasLongTextRef = longTextFlag != 0 && longTextResId.isNotEmpty()
    val isClassicLongText = longTextFlag == 1 && longTextResId.isNotEmpty()
    val isEmptyWithLongMsg = parsedSegments.isEmpty() && hasLongTextRef
    val isWrappedLongMsgForward = soleForward != null && (hasLongTextRef || soleForward.isLongMsgPlaceholder())

    if (!isClassicLongText && !isEmptyWithLongMsg && !isWrappedLongMsgForward) return null

    val resId = longTextResId.ifEmpty { soleForward?.resId.orEmpty() }
    if (resId.isEmpty()) return null

    val items = try {
        client.callService(
            RecvLongMsg,
            RecvLongMsg.Req(resId = resId, isGroup = scene == MessageScene.GROUP),
        )
    } catch (e: Exception) {
        if (e is CancellationException) {
            currentCoroutineContext().ensureActive()
        }
        client.createLogger("MessageParser").w(e) {
            "Failed to expand LongMsg (resId=$resId)"
        }
        return null
    }

    val innerMessages = if (isWrappedLongMsgForward && !isClassicLongText) {
        val candidate = items[resId]
            ?: RecvLongMsg.resolveTargetMessages(items, resId, nestedFileName = null)
            ?: return null
        // Genuine multi-forward bundles live under `"MultiMsg"` with multiple nodes; only flatten
        // single-message LongMsg wrappers (`fileName == resId` or a single inner message).
        if (resId !in items && candidate.size != 1) return null
        candidate
    } else {
        items[resId]
            ?: RecvLongMsg.resolveTargetMessages(items, resId, nestedFileName = null)
            ?: return null
    }

    val innerElems = innerMessages.flatMap { it.messageBody.richText.elems }
    if (innerElems.isEmpty()) return null

    val expanded = buildSegments(
        client = client,
        elems = innerElems,
        scene = scene,
        peerUin = peerUin,
        peerUid = peerUid,
    )
    if (expanded.isEmpty()) return null

    val outerReply = parsedSegments.firstOrNull { it is IncomingSegment.Reply }
    return if (outerReply != null && expanded.none { it is IncomingSegment.Reply }) {
        listOf(outerReply) + expanded
    } else {
        expanded
    }
}

internal suspend fun buildSegments(
    client: AcidifyClient<*>,
    elems: List<Elem>,
    scene: MessageScene,
    peerUin: Long = 0L,
    peerUid: String? = null,
    forwardOuterResId: String? = null,
    forwardAvailableFileNames: Set<String> = emptySet(),
): List<IncomingSegment> {
    val segments = mutableListOf<IncomingSegment>()
    val ctx = MessageParsingContext(
        client = client,
        scene = scene,
        elems = elems,
        peerUin = peerUin,
        peerUid = peerUid,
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
                count = info.count.toInt(),
                isAdded = info.isAdded != 0,
            )
        }
}

private fun extractInlineKeyboard(elems: List<Elem>): InlineKeyboard? {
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
                InlineKeyboard.Modal(
                    content = it.content,
                    confirmText = it.confirmText,
                    cancelText = it.cancelText,
                )
            }
            InlineKeyboard.Button(
                id = button.id,
                label = button.renderData.label,
                visitedLabel = button.renderData.visitedLabel,
                style = button.renderData.style,
                action = InlineKeyboard.Action(
                    type = action.type,
                    data = action.data,
                    unsupportTips = action.unsupportTips,
                    permission = InlineKeyboard.Permission(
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
        if (buttons.isEmpty()) null else InlineKeyboard.Row(buttons = buttons)
    }
    if (rows.isEmpty()) return null
    return InlineKeyboard(
        botAppId = content.botAppId,
        rows = rows,
    )
}

/**
 * Parses offline/private file message body (`MessageBody.msgContent`, corresponding to
 * `FileMsgCodec::ParseOfflineFile`):
 * - Prefers multi-forward extension `PrivateFileExtra.multiForwardExtra.fileExt` (field 6 -> field 2);
 * - Falls back to regular `PrivateFileExtra.notOnlineFile` (field 1).
 */
internal fun parseOfflineFileSegment(msgContent: ByteArray): IncomingSegment.File? {
    if (msgContent.isEmpty()) return null
    val extra = runCatching { msgContent.pbDecode<PrivateFileExtra>() }.getOrNull()
        ?: return null
    val ext = extra.multiForwardExtra?.fileExt
    if (ext != null && (ext.fileUuid.isNotEmpty() || ext.fileName.isNotEmpty())) {
        return IncomingSegment.File(
            fileId = ext.fileUuid,
            fileName = ext.fileName,
            fileSize = ext.fileSize,
            fileHash = ext.fileIdCrc.takeIf { it.isNotEmpty() },
        )
    }
    val notOnlineFile = extra.notOnlineFile
    if (notOnlineFile.fileType != 0 && notOnlineFile.fileType != 3) {
        return null
    }
    if (notOnlineFile.fileUuid.isEmpty() && notOnlineFile.fileName.isEmpty()) {
        return null
    }
    return IncomingSegment.File(
        fileId = notOnlineFile.fileUuid,
        fileName = notOnlineFile.fileName,
        fileSize = notOnlineFile.fileSize,
        fileHash = notOnlineFile.fileIdCrcMedia.takeIf { it.isNotEmpty() },
    )
}

internal suspend fun parseForwardedMessage(
    client: AcidifyClient<*>,
    raw: CommonMessage,
    forwardOuterResId: String? = null,
    forwardAvailableFileNames: Set<String> = emptySet(),
): ForwardedMessage? {
    recordRoutingIdentities(client, raw)
    val routingHead = raw.routingHead
    val contentHead = raw.contentHead
    val senderName = routingHead.commonC2C?.name?.takeIf { it.isNotEmpty() }
        ?: routingHead.group?.groupCard?.takeIf { it.isNotEmpty() }
        ?: "QQ用户"
    val avatarUrl = contentHead.forwardExt?.avatar.orEmpty()
    val message = ForwardedMessage(
        sequence = contentHead.sequence,
        senderName = senderName,
        avatarUrl = avatarUrl,
        timestamp = contentHead.time,
        segments = emptyList(),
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
            client = client,
            elems = raw.messageBody.richText.elems,
            scene = scene,
            peerUin = routingHead.group?.groupCode ?: 0L,
            peerUid = routingHead.fromUid.takeIf { it.isNotEmpty() },
            forwardOuterResId = forwardOuterResId,
            forwardAvailableFileNames = forwardAvailableFileNames,
        )
    }
    if (segments.isEmpty()) {
        return null
    }
    return message.copy(segments = segments)
}

private fun parseLegacyPttSegment(
    ptt: Ptt,
    scene: MessageScene,
    elems: List<Elem>,
): IncomingSegment.Record? {
    val fileId = when (scene) {
        MessageScene.GROUP -> ptt.groupFileKey.decodeToString()
            .ifEmpty { ptt.fileKey }
            .ifEmpty { ptt.fileUuid.decodeToString() }

        else -> ptt.fileUuid.decodeToString()
            .ifEmpty { ptt.fileKey }
    }
    val md5 = ptt.fileMd5.toHexString()
    if (fileId.isBlank() && md5.isEmpty()) {
        return null
    }
    val waveform = elems.firstNotNullOfOrNull { elem ->
        elem.generalFlags?.pbReserve?.pttWaveform
            ?.takeIf { it.isNotEmpty() }
            ?.let(::decodePttWaveformOrEmpty)
            ?.takeIf { it.isNotEmpty() }
    }.orEmpty()
    return IncomingSegment.Record(
        fileId = fileId,
        duration = ptt.time,
        waveform = waveform,
    ).apply {
        fileInfo = FileInfo(
            fileSize = ptt.fileSize,
            fileHash = md5,
            fileName = ptt.fileName,
            type = FileType(
                type = 3,
                voiceFormat = ptt.format,
            ),
            time = ptt.time,
        )
    }
}
