package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.model.IncomingMessage
import org.ntqqrev.acidify.model.MessageRecallReceipt
import org.ntqqrev.acidify.model.OutgoingSegment
import org.ntqqrev.acidify.model.Peer
import org.ntqqrev.acidify.model.SendMessageOptions
import org.ntqqrev.acidify.model.SendMessageResult

public class MessageApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    public suspend fun send(
        peer: Peer,
        segments: List<OutgoingSegment>,
        options: SendMessageOptions = SendMessageOptions(),
    ): SendMessageResult = TODO("SendFriendMessage / SendGroupMessage")

    public suspend fun recall(
        peer: Peer,
        sequence: Long,
        receipt: MessageRecallReceipt? = null,
    ): Unit = TODO("RecallFriendMessage / RecallGroupMessage")

    public suspend fun fetchHistory(
        peer: Peer,
        limit: Int = 20,
        startSequence: Long? = null,
    ): List<IncomingMessage> = TODO("FetchFriendMessages / FetchGroupMessages")

    public suspend fun markRead(
        peer: Peer,
        sequence: Long,
        timestamp: Long = 0L,
    ): Unit = TODO("ReportMessageRead")
}
