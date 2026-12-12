package org.ntqqrev.acidify.js.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.js.model.JsRecallMessageInput
import org.ntqqrev.acidify.js.model.JsSendMessageInput
import org.ntqqrev.acidify.js.model.JsSendMessageOutput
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
        val result = client.messages.send(
            peer = input.peer.toKotlin(),
            segments = listOf(OutgoingSegment.Text(input.text)),
            options = SendMessageOptions(
                clientSequence = input.clientSequence,
                random = input.random,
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
}
