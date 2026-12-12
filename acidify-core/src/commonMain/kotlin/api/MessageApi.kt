package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.message.MessageBuildingContext
import org.ntqqrev.acidify.internal.message.MessageParser
import org.ntqqrev.acidify.internal.message.parseForwardedMessage
import org.ntqqrev.acidify.internal.service.group.FetchGroupExtraInfo
import org.ntqqrev.acidify.internal.service.message.ClickInlineKeyboardButton
import org.ntqqrev.acidify.internal.service.message.FetchFriendMessages
import org.ntqqrev.acidify.internal.service.message.FetchGroupMessages
import org.ntqqrev.acidify.internal.service.message.GetFriendLatestSequence
import org.ntqqrev.acidify.internal.service.message.RecallFriendMessage
import org.ntqqrev.acidify.internal.service.message.RecallGroupMessage
import org.ntqqrev.acidify.internal.service.message.RecvLongMsg
import org.ntqqrev.acidify.internal.service.message.ReportMessageRead
import org.ntqqrev.acidify.internal.service.message.SendFriendMessage
import org.ntqqrev.acidify.internal.service.message.SendGroupMessage
import org.ntqqrev.acidify.model.Peer
import org.ntqqrev.acidify.model.message.ForwardedMessage
import org.ntqqrev.acidify.model.message.HistoryMessages
import org.ntqqrev.acidify.model.message.IncomingMessage
import org.ntqqrev.acidify.model.message.InlineKeyboardClickResult
import org.ntqqrev.acidify.model.message.MessageRecallReceipt
import org.ntqqrev.acidify.model.message.MessageScene
import org.ntqqrev.acidify.model.message.OutgoingSegment
import org.ntqqrev.acidify.model.message.SendMessageOptions
import org.ntqqrev.acidify.model.message.SendMessageResult
import kotlin.random.Random

public class MessageApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    private suspend fun resolvePeerUid(uin: Long, explicitUid: String?): String {
        if (!explicitUid.isNullOrEmpty()) {
            if (uin > 0L) {
                client.config.identityResolver.record(uin, explicitUid)
            }
            return explicitUid
        }
        if (uin == client.uin && client.session.uid.isNotEmpty()) {
            return client.uid
        }
        return client.config.identityResolver.resolveUid(uin)
            ?: throw NoSuchElementException("Cannot resolve uid for uin $uin")
    }

    public suspend fun send(
        peer: Peer,
        segments: List<OutgoingSegment>,
        options: SendMessageOptions = SendMessageOptions(),
    ): SendMessageResult {
        val clientSequence = options.clientSequence ?: Random.nextLong()
        val random = options.random ?: Random.nextInt()

        return when (peer) {
            is Peer.Friend -> {
                val friendUid = resolvePeerUid(peer.uin, peer.uid)
                val buildingCtx = MessageBuildingContext(
                    client = client,
                    scene = MessageScene.FRIEND,
                    peerUin = peer.uin,
                    peerUid = friendUid,
                    segments = segments,
                    onProgress = options.onProgress,
                )
                val elems = buildingCtx.build()
                val result = client.callService(
                    SendFriendMessage,
                    SendFriendMessage.Req(
                        friendUin = peer.uin,
                        friendUid = friendUid,
                        elems = elems,
                        clientSequence = clientSequence,
                        random = random,
                    ),
                )
                result.copy(forwardResId = buildingCtx.rootForwardResId)
            }

            is Peer.Group -> {
                val buildingCtx = MessageBuildingContext(
                    client = client,
                    scene = MessageScene.GROUP,
                    peerUin = peer.uin,
                    peerUid = peer.uin.toString(),
                    segments = segments,
                    onProgress = options.onProgress,
                )
                val elems = buildingCtx.build()
                val result = client.callService(
                    SendGroupMessage,
                    SendGroupMessage.Req(
                        groupUin = peer.uin,
                        elems = elems,
                        clientSequence = clientSequence,
                        random = random,
                    ),
                )
                result.copy(forwardResId = buildingCtx.rootForwardResId)
            }

            is Peer.Temp -> throw IllegalArgumentException("Unsupported message scene: TEMP")
        }
    }

    public suspend fun recall(
        peer: Peer,
        sequence: Long,
        receipt: MessageRecallReceipt? = null,
    ) {
        when (peer) {
            is Peer.Friend -> {
                val friendUid = resolvePeerUid(peer.uin, peer.uid)
                val resolvedReceipt = receipt ?: run {
                    val raw = client.callService(
                        FetchFriendMessages,
                        FetchFriendMessages.Req(friendUid, sequence, sequence),
                    ).firstOrNull() ?: throw IllegalStateException("Message not found (sequence=$sequence)")
                    val contentHead = raw.contentHead
                    MessageRecallReceipt(
                        clientSequence = contentHead.sequence,
                        random = contentHead.random,
                        timestamp = contentHead.time,
                    )
                }
                client.callService(
                    RecallFriendMessage,
                    RecallFriendMessage.Req(
                        targetUid = friendUid,
                        clientSequence = resolvedReceipt.clientSequence,
                        messageSequence = sequence,
                        random = resolvedReceipt.random,
                        timestamp = resolvedReceipt.timestamp,
                    ),
                )
            }

            is Peer.Group -> client.callService(
                RecallGroupMessage,
                RecallGroupMessage.Req(
                    groupUin = peer.uin,
                    sequence = sequence,
                ),
            )

            is Peer.Temp -> throw IllegalArgumentException("Unsupported message scene: TEMP")
        }
    }

    public suspend fun fetchHistory(
        peer: Peer,
        limit: Int = 20,
        startSequence: Long? = null,
    ): HistoryMessages {
        require(limit in 1..30) { "limit must be between 1 and 30" }

        return when (peer) {
            is Peer.Friend -> {
                val friendUid = resolvePeerUid(peer.uin, peer.uid)
                val end = startSequence ?: client.callService(GetFriendLatestSequence, friendUid)
                if (end <= 0L) {
                    return HistoryMessages(emptyList(), null)
                }
                val start = (end - limit + 1).coerceAtLeast(1L)
                val resp = client.callService(
                    FetchFriendMessages,
                    FetchFriendMessages.Req(friendUid, start, end),
                )
                val messages = resp.mapNotNull { MessageParser.parseIncoming(client, it) }
                val nextStartSeq = if (start > 1L) (start - 1L) else null
                HistoryMessages(messages, nextStartSeq)
            }

            is Peer.Group -> {
                val end = startSequence ?: client.callService(FetchGroupExtraInfo, peer.uin).latestMessageSeq
                if (end <= 0L) {
                    return HistoryMessages(emptyList(), null)
                }
                val start = (end - limit + 1).coerceAtLeast(1L)
                val resp = client.callService(
                    FetchGroupMessages,
                    FetchGroupMessages.Req(peer.uin, start, end),
                )
                val messages = resp.mapNotNull { MessageParser.parseIncoming(client, it) }
                val nextStartSeq = if (start > 1L) (start - 1L) else null
                HistoryMessages(messages, nextStartSeq)
            }

            is Peer.Temp -> throw IllegalArgumentException("Unsupported message scene: TEMP")
        }
    }

    public suspend fun fetchMessage(
        peer: Peer,
        sequence: Long,
    ): IncomingMessage? {
        val raw = when (peer) {
            is Peer.Friend -> {
                val friendUid = resolvePeerUid(peer.uin, peer.uid)
                client.callService(
                    FetchFriendMessages,
                    FetchFriendMessages.Req(friendUid, sequence, sequence),
                ).firstOrNull()
            }

            is Peer.Group -> client.callService(
                FetchGroupMessages,
                FetchGroupMessages.Req(peer.uin, sequence, sequence),
            ).firstOrNull()

            is Peer.Temp -> throw IllegalArgumentException("Unsupported message scene: TEMP")
        } ?: return null

        return MessageParser.parseIncoming(client, raw)
    }

    public suspend fun fetchFriendLatestSequence(friendUin: Long): Long {
        val friendUid = resolvePeerUid(friendUin, null)
        return client.callService(GetFriendLatestSequence, friendUid)
    }

    public suspend fun markRead(
        peer: Peer,
        sequence: Long,
        timestamp: Long = 0L,
    ) {
        when (peer) {
            is Peer.Friend -> {
                val friendUid = resolvePeerUid(peer.uin, peer.uid)
                client.callService(
                    ReportMessageRead,
                    ReportMessageRead.Req(
                        groupUin = null,
                        targetUid = friendUid,
                        startSequence = sequence,
                        time = timestamp,
                    ),
                )
            }

            is Peer.Group -> client.callService(
                ReportMessageRead,
                ReportMessageRead.Req(
                    groupUin = peer.uin,
                    targetUid = null,
                    startSequence = sequence,
                    time = 0L,
                ),
            )

            is Peer.Temp -> throw IllegalArgumentException("Unsupported message scene: TEMP")
        }
    }

    public suspend fun fetchForwardedMessages(resId: String): List<ForwardedMessage> {
        val (outerResId, targetFileName) = RecvLongMsg.decodeResId(resId)
        val items = client.callService(RecvLongMsg, RecvLongMsg.Req(outerResId))
        val targetMessages = items[targetFileName] ?: return emptyList()
        return targetMessages.mapNotNull {
            parseForwardedMessage(
                client = client,
                raw = it,
                forwardOuterResId = outerResId,
                forwardAvailableFileNames = items.keys,
            )
        }
    }

    public suspend fun clickInlineKeyboardButton(
        groupUin: Long,
        botAppId: Long,
        messageSequence: Long,
        buttonId: String,
        callbackData: String = "",
    ): InlineKeyboardClickResult = client.callService(
        ClickInlineKeyboardButton,
        ClickInlineKeyboardButton.Req(
            chatType = 1,
            groupUin = groupUin,
            sequence = messageSequence,
            botAppId = botAppId,
            buttonId = buttonId,
            callbackData = callbackData,
        ),
    )

    public suspend fun clickInlineKeyboardButton(
        peer: Peer,
        botAppId: Long,
        messageSequence: Long,
        buttonId: String,
        callbackData: String = "",
    ): InlineKeyboardClickResult = when (peer) {
        is Peer.Friend -> client.callService(
            ClickInlineKeyboardButton,
            ClickInlineKeyboardButton.Req(
                chatType = 2,
                groupUin = null,
                sequence = messageSequence,
                botAppId = botAppId,
                buttonId = buttonId,
                callbackData = callbackData,
            ),
        )

        is Peer.Group -> clickInlineKeyboardButton(
            groupUin = peer.uin,
            botAppId = botAppId,
            messageSequence = messageSequence,
            buttonId = buttonId,
            callbackData = callbackData,
        )

        is Peer.Temp -> throw IllegalArgumentException("Unsupported message scene: TEMP")
    }
}
