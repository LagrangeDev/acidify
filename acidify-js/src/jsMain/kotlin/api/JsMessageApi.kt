package org.ntqqrev.acidify.js.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.js.model.JsForwardedMessage
import org.ntqqrev.acidify.js.model.JsHistoryMessages
import org.ntqqrev.acidify.js.model.JsIncomingMessage
import org.ntqqrev.acidify.js.model.JsInlineKeyboardClickResult
import org.ntqqrev.acidify.js.model.JsPeerInput
import org.ntqqrev.acidify.js.model.JsRecallMessageInput
import org.ntqqrev.acidify.js.model.JsSendMessageInput
import org.ntqqrev.acidify.js.model.JsSendMessageOutput
import org.ntqqrev.acidify.js.model.toJs
import org.ntqqrev.acidify.js.model.toKotlin
import org.ntqqrev.acidify.model.message.MessageRecallReceipt
import org.ntqqrev.acidify.model.message.OutgoingSegment
import org.ntqqrev.acidify.model.message.SendMessageOptions
import kotlin.js.Promise

@JsExport
@JsName("MessageApi")
public class JsMessageApi internal constructor(
    private val client: AcidifyClient<*>,
    private val scope: CoroutineScope,
) {
    public fun send(input: JsSendMessageInput): Promise<JsSendMessageOutput> = scope.promise {
        val rawSegments = input.segments
        val rawText = input.text
        val segments = when {
            rawSegments != null && rawText != null ->
                throw IllegalArgumentException("Provide either text or segments, not both")

            rawSegments != null -> rawSegments.map { it.toKotlin() }
            rawText != null -> listOf(OutgoingSegment.Text(rawText))
            else -> throw IllegalArgumentException("Either text or segments must be provided")
        }
        val result = client.messages.send(
            peer = input.peer.toKotlin(),
            segments = segments,
            options = SendMessageOptions(
                clientSequence = input.clientSequence,
                random = input.random,
                onProgress = input.onProgress,
            ),
        )
        JsSendMessageOutput(result.sequence, result.sendTime, result.forwardResId)
    }

    public fun recall(input: JsRecallMessageInput): Promise<Unit> = scope.promise {
        val receipt = if (input.clientSequence != null && input.random != null && input.timestamp != null) {
            MessageRecallReceipt(input.clientSequence!!, input.random!!, input.timestamp!!)
        } else {
            null
        }
        client.messages.recall(input.peer.toKotlin(), input.sequence, receipt)
    }

    public fun fetchHistory(
        peer: JsPeerInput,
        limit: Int = 20,
        startSequence: Long? = null,
    ): Promise<JsHistoryMessages> = scope.promise {
        client.messages.fetchHistory(
            peer = peer.toKotlin(),
            limit = limit,
            startSequence = startSequence,
        ).toJs()
    }

    public fun fetchMessage(
        peer: JsPeerInput,
        sequence: Long,
    ): Promise<JsIncomingMessage?> = scope.promise {
        client.messages.fetchMessage(peer.toKotlin(), sequence)?.toJs()
    }

    public fun fetchFriendLatestSequence(friendUin: Long): Promise<Long> = scope.promise {
        client.messages.fetchFriendLatestSequence(friendUin)
    }

    public fun markRead(
        peer: JsPeerInput,
        sequence: Long,
        timestamp: Long = 0L,
    ): Promise<Unit> = scope.promise {
        client.messages.markRead(peer.toKotlin(), sequence, timestamp)
    }

    public fun fetchForwardedMessages(resId: String): Promise<Array<JsForwardedMessage>> = scope.promise {
        client.messages.fetchForwardedMessages(resId).map { it.toJs() }.toTypedArray()
    }

    public fun clickInlineKeyboardButton(
        groupUin: Long,
        botAppId: Long,
        messageSequence: Long,
        buttonId: String,
        callbackData: String = "",
    ): Promise<JsInlineKeyboardClickResult> = scope.promise {
        client.messages.clickInlineKeyboardButton(
            groupUin = groupUin,
            botAppId = botAppId,
            messageSequence = messageSequence,
            buttonId = buttonId,
            callbackData = callbackData,
        ).toJs()
    }

    public fun clickInlineKeyboardButtonByPeer(
        peer: JsPeerInput,
        botAppId: Long,
        messageSequence: Long,
        buttonId: String,
        callbackData: String = "",
    ): Promise<JsInlineKeyboardClickResult> = scope.promise {
        client.messages.clickInlineKeyboardButton(
            peer = peer.toKotlin(),
            botAppId = botAppId,
            messageSequence = messageSequence,
            buttonId = buttonId,
            callbackData = callbackData,
        ).toJs()
    }
}
