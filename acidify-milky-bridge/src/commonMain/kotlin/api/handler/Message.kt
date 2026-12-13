package org.ntqqrev.acidify.milky.api.handler

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.ntqqrev.acidify.milky.api.MilkyApiException
import org.ntqqrev.acidify.milky.api.define
import org.ntqqrev.acidify.milky.transform.toMessageScene
import org.ntqqrev.acidify.milky.transform.transformForwardedMessage
import org.ntqqrev.acidify.milky.transform.transformIncomingMessage
import org.ntqqrev.acidify.milky.transform.transformOutgoingSegment
import org.ntqqrev.acidify.model.message.MessageScene
import org.ntqqrev.milky.*

internal val SendPrivateMessage = ApiEndpoint.SendPrivateMessage.define {
    val friend = bot.getFriend(it.userId)
        ?: throw MilkyApiException(-404, "Friend not found")
    val result = friend.sendMessage(
        segments = coroutineScope {
            it.message.map { segment ->
                async {
                    transformOutgoingSegment(
                        scene = MessageScene.FRIEND,
                        peerUin = it.userId,
                        segment = segment,
                    )
                }
            }.awaitAll()
        },
    )
    SendPrivateMessageOutput(
        messageSeq = result.sequence,
        time = result.sendTime,
    )
}

internal val SendGroupMessage = ApiEndpoint.SendGroupMessage.define {
    val group = bot.getGroup(it.groupId)
        ?: throw MilkyApiException(-404, "Group not found")
    val result = group.sendMessage(
        segments = coroutineScope {
            it.message.map { segment ->
                async {
                    transformOutgoingSegment(
                        scene = MessageScene.GROUP,
                        peerUin = it.groupId,
                        segment = segment,
                    )
                }
            }.awaitAll()
        },
    )
    SendGroupMessageOutput(
        messageSeq = result.sequence,
        time = result.sendTime,
    )
}

internal val RecallPrivateMessage = ApiEndpoint.RecallPrivateMessage.define {
    val friend = bot.getFriend(it.userId)
        ?: throw MilkyApiException(-404, "Friend not found")
    friend.recallMessage(sequence = it.messageSeq)
    RecallPrivateMessageOutput()
}

internal val RecallGroupMessage = ApiEndpoint.RecallGroupMessage.define {
    val group = bot.getGroup(it.groupId)
        ?: throw MilkyApiException(-404, "Group not found")
    group.recallMessage(sequence = it.messageSeq)
    RecallGroupMessageOutput()
}

internal val GetMessage = ApiEndpoint.GetMessage.define {
    val message = when (it.messageScene.toMessageScene()) {
        MessageScene.FRIEND -> {
            val friend = bot.getFriend(it.peerId)
                ?: throw MilkyApiException(-404, "Friend not found")
            friend.fetchMessage(it.messageSeq)
        }

        MessageScene.GROUP -> {
            val group = bot.getGroup(it.peerId)
                ?: throw MilkyApiException(-404, "Group not found")
            group.fetchMessage(it.messageSeq)
        }

        else -> throw MilkyApiException(-400, "Unsupported message scene")
    } ?: throw MilkyApiException(-404, "Message not found")
    val transformedMessage = transformIncomingMessage(message)
        ?: throw MilkyApiException(-404, "Message transformation failed")
    GetMessageOutput(
        message = transformedMessage,
    )
}

internal val GetHistoryMessages = ApiEndpoint.GetHistoryMessages.define {
    if (it.limit !in 1..30) {
        throw MilkyApiException(-400, "Limit must be between 1 and 30")
    }
    val historyMessages = when (it.messageScene.toMessageScene()) {
        MessageScene.FRIEND -> {
            val friend = bot.getFriend(it.peerId)
                ?: throw MilkyApiException(-404, "Friend not found")
            friend.fetchHistory(
                limit = it.limit,
                startSequence = it.startMessageSeq,
            )
        }

        MessageScene.GROUP -> {
            val group = bot.getGroup(it.peerId)
                ?: throw MilkyApiException(-404, "Group not found")
            group.fetchHistory(
                limit = it.limit,
                startSequence = it.startMessageSeq,
            )
        }

        else -> throw MilkyApiException(-400, "Unsupported message scene")
    }
    val transformedMessages = historyMessages.messages.mapNotNull { msg ->
        transformIncomingMessage(msg)
    }
    GetHistoryMessagesOutput(
        messages = transformedMessages,
        nextMessageSeq = historyMessages.nextStartSequence,
    )
}

internal val GetResourceTempUrl = ApiEndpoint.GetResourceTempUrl.define {
    GetResourceTempUrlOutput(
        url = bot.client.media.getDownloadUrl(it.resourceId),
    )
}

internal val GetForwardedMessages = ApiEndpoint.GetForwardedMessages.define {
    val forwardedMessages = bot.client.messages.fetchForwardedMessages(it.forwardId)
    val transformedMessages = coroutineScope {
        forwardedMessages.map { msg ->
            async { transformForwardedMessage(msg) }
        }.awaitAll()
    }
    GetForwardedMessagesOutput(
        messages = transformedMessages,
    )
}

internal val MarkMessageAsRead = ApiEndpoint.MarkMessageAsRead.define {
    when (it.messageScene.toMessageScene()) {
        MessageScene.FRIEND -> {
            val friend = bot.getFriend(it.peerId)
                ?: throw MilkyApiException(-404, "Friend not found")
            val message = friend.fetchMessage(it.messageSeq)
                ?: throw MilkyApiException(-404, "Message not found")
            friend.markRead(
                sequence = it.messageSeq,
                timestamp = message.timestamp,
            )
        }

        MessageScene.GROUP -> {
            val group = bot.getGroup(it.peerId)
                ?: throw MilkyApiException(-404, "Group not found")
            group.markRead(sequence = it.messageSeq)
        }

        else -> throw MilkyApiException(-400, "Unsupported message scene")
    }
    MarkMessageAsReadOutput()
}
