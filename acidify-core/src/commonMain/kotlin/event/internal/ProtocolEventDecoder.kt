@file:OptIn(UnsafeAcidifyApi::class)

package org.ntqqrev.acidify.event.internal

import io.ktor.http.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.*
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.UnsafeAcidifyApi
import org.ntqqrev.acidify.event.ProtocolEvent
import org.ntqqrev.acidify.internal.message.DatalineParser
import org.ntqqrev.acidify.internal.message.MessageParser
import org.ntqqrev.acidify.internal.proto.message.CommonMessage
import org.ntqqrev.acidify.internal.proto.message.PushMsg
import org.ntqqrev.acidify.internal.proto.message.RoutingHead
import org.ntqqrev.acidify.internal.proto.message.action.PttTransPush
import org.ntqqrev.acidify.internal.proto.message.extra.*
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.model.Peer
import org.ntqqrev.acidify.model.RawSsoPacket
import org.ntqqrev.acidify.model.mail.MailNotification
import org.ntqqrev.acidify.model.message.IncomingSegment

/**
 * Decoder from raw SSO server pushes to [ProtocolEvent]s.
 *
 * Runs off the socket receive loop because long-message expansion or identity resolution
 * may issue SSO RPCs.
 */
internal object ProtocolEventDecoder {
    private const val CMD_MSG_PUSH = "trpc.msg.olpush.OlPushService.MsgPush"

    private val messageTypes = setOf(
        141, // TempMessage
        166, // FriendMessage
        208, // FriendRecordMessage
        529, // FriendFileMessage
        82, // GroupMessage
    )

    internal suspend fun decode(
        client: AcidifyClient<*>,
        push: RawSsoPacket.Push,
    ): List<ProtocolEvent> {
        if (push.command != CMD_MSG_PUSH) {
            return emptyList()
        }

        return try {
            decodeMsgPush(client, push.payload)
        } catch (e: Exception) {
            if (e is CancellationException) {
                currentCoroutineContext().ensureActive()
            }
            client.createLogger("ProtocolEventDecoder").w(e) {
                "Failed to decode MsgPush (seq=${push.sequence})"
            }
            emptyList()
        }
    }

    private suspend fun decodeMsgPush(
        client: AcidifyClient<*>,
        payload: ByteArray,
    ): List<ProtocolEvent> {
        val commonMsg = payload.pbDecode<PushMsg>().message
        val contentHead = commonMsg.contentHead
        val routingHead = commonMsg.routingHead
        val msgContent = commonMsg.messageBody.msgContent

        recordIdentity(client, routingHead.fromUin, routingHead.fromUid)
        recordIdentity(client, routingHead.toUin, routingHead.toUid)

        if (DatalineParser.isDatalineMessage(commonMsg)) {
            val datalineMsg = DatalineParser.parse(client, commonMsg) ?: return emptyList()
            return listOf(ProtocolEvent.DatalineMessageReceived(datalineMsg))
        }

        if (contentHead.type in messageTypes) {
            return parseMessage(client, commonMsg)
        }

        if (msgContent.isEmpty()) {
            return emptyList()
        }

        return when (contentHead.type) {
            84 -> parseGroupJoinRequest(client, msgContent)
            87 -> parseGroupInvitation(client, msgContent)
            525 -> parseGroupInvitedJoinRequest(client, msgContent)
            44 -> parseGroupAdminChange(client, msgContent)
            33 -> parseGroupMemberIncrease(client, msgContent)
            34 -> parseGroupMemberDecrease(client, msgContent)

            0x210 -> when (contentHead.subType) {
                8 -> parseFriendReadNotify(client, msgContent)
                35 -> parseFriendRequest(client, routingHead, msgContent)
                61 -> parseVoiceTranscribed(client, msgContent)
                290 -> parseFriendNudge(client, routingHead, msgContent)
                138, 139 -> parseFriendRecall(client, contentHead.subType, msgContent)
                39 -> parseExtSnsFlagChange(client, msgContent)
                0x172 -> parseQQMailNotify(msgContent)
                else -> emptyList()
            }

            0x2DC -> when (contentHead.subType) {
                1 -> parseGroupReadNotify(msgContent)
                12 -> parseGroupMute(client, msgContent)
                20 -> parseGroupGrayTip(msgContent)
                21 -> parseGroupEssenceMessageChange(msgContent)
                17 -> parseGroupRecall(client, msgContent)
                16 -> parseGroupGeneral0x2DC(client, msgContent)
                else -> emptyList()
            }

            else -> emptyList()
        }
    }

    private suspend fun parseMessage(
        client: AcidifyClient<*>,
        commonMsg: CommonMessage,
    ): List<ProtocolEvent> {
        val msg = MessageParser.parseIncoming(client, commonMsg) ?: return emptyList()
        recordIdentity(client, msg.senderUin, msg.senderUid)

        val events = mutableListOf<ProtocolEvent>(ProtocolEvent.MessageReceived(msg))

        val inviteLightApp = msg.segments
            .filterIsInstance<IncomingSegment.LightApp>()
            .firstOrNull()
            ?.takeIf { it.appName == "com.tencent.qun.invite" || it.appName == "com.tencent.tuwen.lua" }
        if (inviteLightApp != null) {
            val jumpUrl = try {
                Json.parseToJsonElement(inviteLightApp.jsonPayload)
                    .jsonObject
                    .takeIf { obj -> obj["bizsrc"]?.jsonPrimitive?.contentOrNull == "qun.invite" }
                    ?.get("meta")
                    ?.jsonObject
                    ?.get("news")
                    ?.jsonObject
                    ?.get("jumpUrl")
                    ?.jsonPrimitive
                    ?.contentOrNull
            } catch (_: Exception) {
                null
            }
            val parsedUrl = jumpUrl?.let { parseUrl(it) }
            val groupUin = parsedUrl?.parameters?.get("groupcode")?.toLongOrNull()
            val invitationSeq = parsedUrl?.parameters?.get("msgseq")?.toLongOrNull()
            if (groupUin != null && invitationSeq != null) {
                events += ProtocolEvent.GroupInvitationPush(
                    groupUin = groupUin,
                    invitorUid = msg.senderUid,
                    invitorUin = msg.senderUin.takeIf { it > 0L },
                    invitationSeq = invitationSeq,
                )
            }
        }

        val file = msg.segments
            .filterIsInstance<IncomingSegment.File>()
            .firstOrNull()
        if (file != null) {
            when (val peer = msg.peer) {
                is Peer.Friend -> {
                    val isSelf = msg.senderUin == client.session.uin
                    val receiverUin = if (isSelf) {
                        peer.uin
                    } else {
                        commonMsg.routingHead.toUin.takeIf { it > 0L } ?: client.session.uin
                    }
                    val receiverUid = if (isSelf) {
                        peer.uid.orEmpty()
                    } else {
                        commonMsg.routingHead.toUid.ifEmpty { client.session.uid }
                    }
                    events += ProtocolEvent.FriendFileUploaded(
                        senderUin = msg.senderUin,
                        senderUid = msg.senderUid,
                        receiverUin = receiverUin,
                        receiverUid = receiverUid,
                        isSelf = isSelf,
                        fileId = file.fileId,
                        fileName = file.fileName,
                        fileSize = file.fileSize,
                        fileHash = file.fileHash,
                    )
                }

                is Peer.Group -> {
                    events += ProtocolEvent.GroupFileUploaded(
                        groupUin = peer.uin,
                        senderUin = msg.senderUin,
                        senderUid = msg.senderUid,
                        fileId = file.fileId,
                        fileName = file.fileName,
                        fileSize = file.fileSize,
                    )
                }

                is Peer.Temp -> Unit
            }
        }

        return events
    }

    private suspend fun parseGroupJoinRequest(
        client: AcidifyClient<*>,
        msgContent: ByteArray,
    ): List<ProtocolEvent> {
        val content = msgContent.pbDecode<GroupJoinRequest>()
        if (content.groupUin == 0L || content.memberUid.isEmpty()) {
            return emptyList()
        }
        return listOf(
            ProtocolEvent.GroupJoinRequestPush(
                groupUin = content.groupUin,
                memberUid = content.memberUid,
                memberUin = resolveUin(client, content.memberUid),
            )
        )
    }

    private suspend fun parseGroupInvitation(
        client: AcidifyClient<*>,
        msgContent: ByteArray,
    ): List<ProtocolEvent> {
        val content = msgContent.pbDecode<GroupInvitation>()
        if (content.groupUin == 0L || content.invitorUid.isEmpty()) {
            return emptyList()
        }
        return listOf(
            ProtocolEvent.GroupInvitationPush(
                groupUin = content.groupUin,
                invitorUid = content.invitorUid,
                invitorUin = resolveUin(client, content.invitorUid),
            )
        )
    }

    private suspend fun parseGroupInvitedJoinRequest(
        client: AcidifyClient<*>,
        msgContent: ByteArray,
    ): List<ProtocolEvent> {
        val content = msgContent.pbDecode<GroupInvitedJoinRequest>()
        if (content.command != 87) {
            return emptyList()
        }
        val inner = content.info?.inner ?: return emptyList()
        return listOf(
            ProtocolEvent.GroupInvitedJoinRequestPush(
                groupUin = inner.groupUin,
                invitorUid = inner.invitorUid,
                invitorUin = resolveUin(client, inner.invitorUid),
                targetUid = inner.targetUid,
                targetUin = resolveUin(client, inner.targetUid),
            )
        )
    }

    private suspend fun parseGroupAdminChange(
        client: AcidifyClient<*>,
        msgContent: ByteArray,
    ): List<ProtocolEvent> {
        val content = msgContent.pbDecode<GroupAdminChange>()
        val body = content.body ?: return emptyList()
        val [targetUid, isSet] = when {
            body.set != null -> body.set.targetUid to true
            body.unset != null -> body.unset.targetUid to false
            else -> return emptyList()
        }
        return listOf(
            ProtocolEvent.GroupAdminChanged(
                groupUin = content.groupUin,
                userUin = resolveUin(client, targetUid),
                userUid = targetUid,
                isSet = isSet,
            )
        )
    }

    private suspend fun parseGroupMemberIncrease(
        client: AcidifyClient<*>,
        msgContent: ByteArray,
    ): List<ProtocolEvent> {
        val content = msgContent.pbDecode<GroupMemberChange>()
        val operatorUid = content.operatorInfo?.decodeToString() ?: return emptyList()
        val memberUid = content.memberUid
        val memberUin = resolveUin(client, memberUid)
        val operatorUin = resolveUin(client, operatorUid)

        return when (content.type) {
            130 -> listOf(
                ProtocolEvent.GroupMemberIncreased(
                    groupUin = content.groupUin,
                    userUin = memberUin,
                    userUid = memberUid,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                    invitorUin = null,
                    invitorUid = null,
                )
            )

            131 -> listOf(
                ProtocolEvent.GroupMemberIncreased(
                    groupUin = content.groupUin,
                    userUin = memberUin,
                    userUid = memberUid,
                    operatorUin = null,
                    operatorUid = null,
                    invitorUin = operatorUin,
                    invitorUid = operatorUid,
                )
            )

            else -> emptyList()
        }
    }

    private suspend fun parseGroupMemberDecrease(
        client: AcidifyClient<*>,
        msgContent: ByteArray,
    ): List<ProtocolEvent> {
        val content = msgContent.pbDecode<GroupMemberChange>()
        val memberUid = content.memberUid
        val memberUin = resolveUin(client, memberUid)
        val operatorUid = content.operatorInfo
            ?.takeIf { it.isNotEmpty() }
            ?.pbDecode<GroupMemberChange.OperatorInfo>()
            ?.body
            ?.uid
            ?.takeIf { it.isNotEmpty() }
        val operatorUin = operatorUid?.let { resolveUin(client, it) }

        return when (content.type) {
            129 if operatorUid != null -> listOf(
                ProtocolEvent.GroupDisbanded(
                    groupUin = content.groupUin,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                )
            )

            else -> listOf(
                ProtocolEvent.GroupMemberDecreased(
                    groupUin = content.groupUin,
                    userUin = memberUin,
                    userUid = memberUid,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                )
            )
        }
    }

    private suspend fun parseFriendReadNotify(
        client: AcidifyClient<*>,
        msgContent: ByteArray,
    ): List<ProtocolEvent> {
        val content = msgContent.pbDecode<FriendReadNotify>()
        return content.uinPairReadInfos.mapNotNull { info ->
            if (info.aioType == 3 || info.aioType == 4 || info.peerUid.isEmpty()) {
                return@mapNotNull null
            }
            if (info.lastReadSeq == 0L && info.lastReadTime == 0L) {
                return@mapNotNull null
            }
            val userUin = resolveUin(client, info.peerUid) ?: 0L
            ProtocolEvent.ReadReceipt(
                peer = Peer.Friend(uin = userUin, uid = info.peerUid),
                readSequence = info.lastReadSeq,
                readTime = info.lastReadTime,
            )
        }
    }

    private suspend fun parseFriendRequest(
        client: AcidifyClient<*>,
        routingHead: RoutingHead,
        msgContent: ByteArray,
    ): List<ProtocolEvent> {
        val content = msgContent.pbDecode<FriendRequest>()
        val body = content.body ?: return emptyList()
        val fromUid = body.fromUid
        val fromUin = routingHead.fromUin
        recordIdentity(client, fromUin, fromUid)
        val via = body.via ?: msgContent.pbDecode<FriendRequestExtractVia>().body?.via ?: ""

        return listOf(
            ProtocolEvent.FriendRequestReceived(
                initiatorUin = fromUin,
                initiatorUid = fromUid,
                comment = body.message,
                via = via,
            )
        )
    }

    private suspend fun parseVoiceTranscribed(
        client: AcidifyClient<*>,
        msgContent: ByteArray,
    ): List<ProtocolEvent> {
        val push = msgContent.pbDecode<PttTransPush>()
        push.streamItem?.let { streamItem ->
            if (streamItem.errorCode != 0) {
                client.voiceTranscriptionContext.clearSession(streamItem.sessionId)
                client.createLogger("ProtocolEventDecoder").w {
                    "Voice transcription stream push failed: errorCode=${streamItem.errorCode}, " +
                            "msgId=${streamItem.sessionId}, fileId=${streamItem.uuid}, md5=${streamItem.md5}"
                }
                return emptyList()
            }
            val (chunk, needFix) = when {
                streamItem.fixed != null -> streamItem.fixed to true
                streamItem.incremental != null -> streamItem.incremental to false
                else -> {
                    client.createLogger("ProtocolEventDecoder").w {
                        "Voice transcription stream push missing text chunk: msgId=${streamItem.sessionId}"
                    }
                    return emptyList()
                }
            }
            val assembled = client.voiceTranscriptionContext.accumulate(
                msgId = streamItem.sessionId,
                isStream = true,
                curIdx = streamItem.curIdx,
                needFix = needFix,
                pos = chunk.pos,
                len = chunk.len,
                total = chunk.total,
                seq = chunk.seq,
                text = chunk.text,
            ) ?: return emptyList()
            return listOf(
                ProtocolEvent.VoiceTranscribed(
                    requestId = streamItem.sessionId,
                    senderUin = streamItem.senderUin,
                    fileId = streamItem.uuid,
                    text = assembled,
                ),
            )
        }

        val item = push.item ?: return emptyList()
        if (item.errorCode != 0) {
            client.voiceTranscriptionContext.clearSession(item.sessionId)
            client.createLogger("ProtocolEventDecoder").w {
                "Voice transcription push failed: errorCode=${item.errorCode}, " +
                        "msgId=${item.sessionId}, fileId=${item.uuid}, md5=${item.md5}"
            }
            return emptyList()
        }
        val assembled = client.voiceTranscriptionContext.accumulate(
            msgId = item.sessionId,
            isStream = false,
            curIdx = 0,
            needFix = false,
            pos = item.pos,
            len = item.len,
            total = item.total,
            seq = item.seq,
            text = item.text,
        ) ?: return emptyList()
        return listOf(
            ProtocolEvent.VoiceTranscribed(
                requestId = item.sessionId,
                senderUin = item.senderUin,
                fileId = item.uuid,
                text = assembled,
            ),
        )
    }

    private fun parseFriendNudge(
        client: AcidifyClient<*>,
        routingHead: RoutingHead,
        msgContent: ByteArray,
    ): List<ProtocolEvent> {
        val content = msgContent.pbDecode<GeneralGrayTip>()
        if (content.bizType != 12) return emptyList()
        val fromUin = routingHead.fromUin
        val uin1 = content.templateParams["uin_str1"]?.toLongOrNull() ?: return emptyList()
        val uin2 = content.templateParams["uin_str2"]?.toLongOrNull() ?: return emptyList()
        val action = content.templateParams["action_str"]
            ?: content.templateParams["alt_str1"] ?: ""
        val actionImgUrl = content.templateParams["action_img_url"] ?: ""
        val suffix = content.templateParams["suffix_str"] ?: ""
        val selfUin = client.session.uin

        return listOf(
            ProtocolEvent.FriendNudge(
                userUin = fromUin,
                isSelfSend = selfUin > 0L && uin1 == selfUin,
                isSelfReceive = selfUin > 0L && uin2 == selfUin,
                displayAction = action,
                displaySuffix = suffix,
                displayActionImgUrl = actionImgUrl,
            )
        )
    }

    private suspend fun parseFriendRecall(
        client: AcidifyClient<*>,
        subType: Int,
        msgContent: ByteArray,
    ): List<ProtocolEvent> {
        val content = msgContent.pbDecode<FriendRecall>()
        val body = content.body ?: return emptyList()
        val fromUid = body.fromUid
        val toUid = body.toUid
        val selfUid = client.session.uid
        val isSelfRecall = (selfUid.isNotEmpty() && fromUid == selfUid) ||
                (subType == 139 && (selfUid.isEmpty() || toUid != selfUid))
        val peerUid = if (isSelfRecall) toUid else fromUid
        val peerUin = resolveUin(client, peerUid) ?: 0L
        val fromUin = resolveUin(client, fromUid)

        return listOf(
            ProtocolEvent.MessageRecalled(
                peer = Peer.Friend(uin = peerUin, uid = peerUid),
                sequence = body.sequence.toLong(),
                senderUin = fromUin,
                senderUid = fromUid,
                operatorUin = fromUin,
                operatorUid = fromUid,
                displaySuffix = body.tipInfo?.tip ?: "",
            )
        )
    }

    private suspend fun parseExtSnsFlagChange(
        client: AcidifyClient<*>,
        msgContent: ByteArray,
    ): List<ProtocolEvent> {
        val content = msgContent.pbDecode<ExtSnsFlagChange>()
        val events = mutableListOf<ProtocolEvent>()
        var categoryChanged = false

        for (body in content.bodies) {
            if (body.type in 0..4 && body.configuration == null) {
                categoryChanged = true
                continue
            }
            if (body.type == 5) {
                val delUids = body.delFriend?.uids.orEmpty()
                for (uid in delUids.asSequence().filter { it.isNotEmpty() }.distinct()) {
                    events.add(
                        ProtocolEvent.FriendDeleted(
                            friendUin = resolveUin(client, uid),
                            friendUid = uid,
                        )
                    )
                }
                continue
            }
            val configuration = body.configuration ?: continue

            for (configBody in configuration.bodies) {
                if (configBody.result != 0) continue
                val uid = configBody.uid
                val groupUin = configBody.groupUin
                var friendUinResolved = false
                var friendUin: Long? = null
                suspend fun getFriendUin(): Long? {
                    if (!friendUinResolved) {
                        friendUin = if (uid.isNotEmpty()) resolveUin(client, uid) else null
                        friendUinResolved = true
                    }
                    return friendUin
                }

                var specialCareOpen: Boolean? = null
                var specialCareZone: Boolean? = null
                var specialCareRingId: String? = null

                for (info in configBody.infos) {
                    val isTrue = info.value.isNotEmpty()
                    when (info.extSnsFlagKey) {
                        13569 if groupUin != null -> events.add(
                            ProtocolEvent.PinChanged(
                                peer = Peer.Group(groupUin),
                                isPinned = isTrue,
                            )
                        )

                        13578 if uid.isNotEmpty() -> {
                            val uin = getFriendUin() ?: 0L
                            events.add(
                                ProtocolEvent.PinChanged(
                                    peer = Peer.Friend(uin = uin, uid = uid),
                                    isPinned = isTrue,
                                )
                            )
                        }

                        13579 if uid.isNotEmpty() -> {
                            if (info.value.isEmpty() || info.value.size >= 4) {
                                val enabled = info.value.size >= 4 &&
                                        (4 until minOf(8, info.value.size)).any { info.value[it] == 0xff.toByte() }
                                events.add(
                                    ProtocolEvent.FriendDoNotDisturbChanged(
                                        friendUin = getFriendUin(),
                                        friendUid = uid,
                                        enabled = enabled,
                                    )
                                )
                            }
                        }

                        13573 if uid.isNotEmpty() -> {
                            specialCareOpen = isTrue
                        }

                        13572 if uid.isNotEmpty() -> {
                            specialCareZone = isTrue
                            if (isTrue) {
                                specialCareOpen = true
                            }
                        }

                        13580 if uid.isNotEmpty() -> {
                            specialCareRingId = decodeSpecialCareRingId(info.value)
                        }
                    }
                }

                if (uid.isNotEmpty() &&
                    (specialCareOpen != null || specialCareZone != null || specialCareRingId != null)
                ) {
                    events.add(
                        ProtocolEvent.FriendSpecialCareChanged(
                            friendUin = getFriendUin(),
                            friendUid = uid,
                            isSpecialCare = specialCareOpen,
                            isSpecialCareZone = specialCareZone,
                            specialCareRingId = specialCareRingId,
                        )
                    )
                }
            }
        }

        if (categoryChanged) {
            events.add(ProtocolEvent.FriendCategoriesChanged)
        }

        return events
    }

    private fun parseQQMailNotify(msgContent: ByteArray): List<ProtocolEvent> {
        val notify = msgContent.pbDecode<QQMailNotify>()
        return listOf(
            ProtocolEvent.MailNotificationReceived(
                MailNotification(
                    uin = notify.uin,
                    id = notify.id,
                    type = notify.type,
                    mailboxId = notify.mailboxId,
                    senderInfo = notify.senderInfo,
                    senderName = notify.senderName,
                    senderEmail = notify.senderEmail,
                    senderTime = notify.senderTime,
                    senderZone = notify.senderZone,
                    receiverEmail = notify.receiverEmail,
                    receiverName = notify.receiverName,
                    size = notify.size,
                    status = notify.status,
                    title = notify.title,
                    brief = notify.brief,
                    readUrl = notify.readUrl,
                    senderLogo = notify.senderLogo,
                    readUrlByCode = notify.readUrlByCode,
                ),
            ),
        )
    }

    private fun decodeSpecialCareRingId(raw: ByteArray): String {
        if (raw.size < 4) return ""
        val value = ((raw[0].toInt() and 0xff).toUInt() shl 24) or
                ((raw[1].toInt() and 0xff).toUInt() shl 16) or
                ((raw[2].toInt() and 0xff).toUInt() shl 8) or
                (raw[3].toInt() and 0xff).toUInt()
        return value.toString()
    }

    private fun parseGroupReadNotify(msgContent: ByteArray): List<ProtocolEvent> {
        val content = msgContent.pbDecode<GroupReadNotify>()
        if (content.groupUin == 0L || content.readSeq == 0L) {
            return emptyList()
        }
        return listOf(
            ProtocolEvent.ReadReceipt(
                peer = Peer.Group(content.groupUin),
                readSequence = content.readSeq,
            )
        )
    }

    private suspend fun parseGroupMute(
        client: AcidifyClient<*>,
        msgContent: ByteArray,
    ): List<ProtocolEvent> {
        val content = msgContent.pbDecode<GroupMute>()
        val groupUin = content.groupUin
        val operatorUid = content.operatorUid
        val operatorUin = resolveUin(client, operatorUid)
        val state = content.info?.state ?: return emptyList()
        val targetUid = state.targetUid
        val duration = state.duration

        return if (targetUid != null) {
            listOf(
                ProtocolEvent.GroupMuted(
                    groupUin = groupUin,
                    userUin = resolveUin(client, targetUid),
                    userUid = targetUid,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                    durationSeconds = duration,
                )
            )
        } else {
            listOf(
                ProtocolEvent.GroupWholeMuted(
                    groupUin = groupUin,
                    operatorUin = operatorUin,
                    operatorUid = operatorUid,
                    isMute = duration != 0,
                )
            )
        }
    }

    private fun parseGroupGrayTip(msgContent: ByteArray): List<ProtocolEvent> {
        val wrapper = GroupGeneral0x2DC(msgContent)
        val body = wrapper.body
        val content = body.generalGrayTip ?: return emptyList()
        if (content.bizType != 12) return emptyList()

        val groupUin = if (body.groupUin != 0L) body.groupUin else wrapper.groupUin
        val uin1 = content.templateParams["uin_str1"]?.toLongOrNull() ?: return emptyList()
        val uin2 = content.templateParams["uin_str2"]?.toLongOrNull() ?: return emptyList()
        val action = content.templateParams["action_str"]
            ?: content.templateParams["alt_str1"] ?: ""
        val actionImgUrl = content.templateParams["action_img_url"] ?: ""
        val suffix = content.templateParams["suffix_str"] ?: ""

        return listOf(
            ProtocolEvent.GroupNudge(
                groupUin = groupUin,
                senderUin = uin1,
                receiverUin = uin2,
                displayAction = action,
                displaySuffix = suffix,
                displayActionImgUrl = actionImgUrl,
            )
        )
    }

    private fun parseGroupEssenceMessageChange(msgContent: ByteArray): List<ProtocolEvent> {
        val wrapper = GroupGeneral0x2DC(msgContent)
        val content = wrapper.body.essenceMessageChange ?: return emptyList()
        return listOf(
            ProtocolEvent.GroupEssenceMessageChanged(
                groupUin = content.groupUin,
                sequence = content.msgSequence.toLong(),
                isSet = content.setFlag == 1,
                operatorUin = content.operatorUin,
                senderUin = content.memberUin,
            )
        )
    }

    private suspend fun parseGroupRecall(
        client: AcidifyClient<*>,
        msgContent: ByteArray,
    ): List<ProtocolEvent> {
        val wrapper = GroupGeneral0x2DC(msgContent)
        val body = wrapper.body
        val content = body.recall ?: return emptyList()
        val groupUin = if (body.groupUin != 0L) body.groupUin else wrapper.groupUin
        val operatorUid = content.operatorUid
        val operatorUin = resolveUin(client, operatorUid)
        val displaySuffix = content.tipInfo?.tip ?: ""

        return content.recallMessages.map { recall ->
            val authorUid = recall.authorUid
            ProtocolEvent.MessageRecalled(
                peer = Peer.Group(groupUin),
                sequence = recall.sequence.toLong(),
                senderUin = resolveUin(client, authorUid),
                senderUid = authorUid,
                operatorUin = operatorUin,
                operatorUid = operatorUid,
                displaySuffix = displaySuffix,
            )
        }
    }

    private suspend fun parseGroupGeneral0x2DC(
        client: AcidifyClient<*>,
        msgContent: ByteArray,
    ): List<ProtocolEvent> {
        val wrapper = GroupGeneral0x2DC(msgContent)
        val body = wrapper.body
        return when (body.type) {
            1 -> when (body.serviceType) {
                6 -> parseGroupSpecialTitleGrant(wrapper, body)
                12 -> parseGroupNameChange(client, wrapper, body)
                else -> emptyList()
            }

            17 -> parseGroupMsgMaskChange(wrapper, body)

            36 -> when (body.serviceType) {
                35 -> parseGroupReaction(client, wrapper, body)
                else -> emptyList()
            }

            else -> emptyList()
        }
    }

    private val aioGrayTipsNoticeTag = Regex("""<(\{(?:[^{}"\\]|"(?:\\.|[^"\\])*")*\})>""")

    private fun parseGroupSpecialTitleGrant(
        wrapper: GroupGeneral0x2DC,
        body: GroupGeneral0x2DC.NotifyMsgBody,
    ): List<ProtocolEvent> {
        val grant = body.eventParam?.pbDecode<AioGrayTipsInfo>() ?: return emptyList()
        if (grant.uin <= 0) return emptyList()

        // A flat JSON object inside <...>; quoted names and titles may themselves contain }>.
        val title = aioGrayTipsNoticeTag.findAll(grant.content).firstNotNullOfOrNull { match ->
            val tag = try {
                Json.parseToJsonElement(match.groupValues[1]) as? JsonObject
            } catch (_: Exception) {
                null
            } ?: return@firstNotNullOfOrNull null
            if ((tag["cmd"] as? JsonPrimitive)?.intOrNull != 1) return@firstNotNullOfOrNull null
            (tag["text"] as? JsonPrimitive)?.takeIf { it.isString && it.content.isNotEmpty() }?.content
        } ?: return emptyList()

        val groupUin = if (wrapper.groupUin != 0L) wrapper.groupUin else body.groupUin
        return listOf(
            ProtocolEvent.GroupSpecialTitleGranted(
                groupUin = groupUin,
                userUin = grant.uin,
                specialTitle = title,
            )
        )
    }

    private suspend fun parseGroupNameChange(
        client: AcidifyClient<*>,
        wrapper: GroupGeneral0x2DC,
        body: GroupGeneral0x2DC.NotifyMsgBody,
    ): List<ProtocolEvent> {
        val eventParam = body.eventParam ?: return emptyList()
        val content = eventParam.pbDecode<AioGrayTipsInfo>()
        val groupUin = if (body.groupUin != 0L) body.groupUin else wrapper.groupUin
        val operatorUid = body.operatorUid ?: return emptyList()

        return listOf(
            ProtocolEvent.GroupNameChanged(
                groupUin = groupUin,
                name = content.content,
                operatorUin = resolveUin(client, operatorUid),
                operatorUid = operatorUid,
            )
        )
    }

    private fun parseGroupMsgMaskChange(
        wrapper: GroupGeneral0x2DC,
        body: GroupGeneral0x2DC.NotifyMsgBody,
    ): List<ProtocolEvent> {
        val groupUin = if (body.groupUin != 0L) body.groupUin else wrapper.groupUin
        if (groupUin == 0L) return emptyList()
        return listOf(
            ProtocolEvent.GroupMsgMaskChanged(
                groupUin = groupUin,
                msgMask = null,
            )
        )
    }

    private suspend fun parseGroupReaction(
        client: AcidifyClient<*>,
        wrapper: GroupGeneral0x2DC,
        body: GroupGeneral0x2DC.NotifyMsgBody,
    ): List<ProtocolEvent> {
        val dataMiddle = body.reaction?.data?.data ?: return emptyList()
        val target = dataMiddle.target ?: return emptyList()
        val dataInner = dataMiddle.data ?: return emptyList()

        val groupUin = if (body.groupUin != 0L) body.groupUin else wrapper.groupUin
        val operatorUid = dataInner.operatorUid

        return listOf(
            ProtocolEvent.GroupReactionChanged(
                groupUin = groupUin,
                sequence = target.sequence.toLong(),
                userUin = resolveUin(client, operatorUid),
                userUid = operatorUid,
                code = dataInner.code,
                count = dataInner.count,
                isAdd = dataInner.type == 1,
                reactionType = dataInner.reactionType,
            )
        )
    }

    private suspend fun recordIdentity(
        client: AcidifyClient<*>,
        uin: Long,
        uid: String,
    ) {
        if (uin > 0L && uid.isNotEmpty()) {
            client.config.identityResolver.record(uin, uid)
        }
    }

    private suspend fun resolveUin(
        client: AcidifyClient<*>,
        uid: String,
    ): Long? {
        if (uid.isEmpty()) return null
        val session = client.session
        if (uid == session.uid && session.uin > 0L) {
            return session.uin
        }
        return client.config.identityResolver.resolveUin(uid)
    }
}
