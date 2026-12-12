package org.ntqqrev.acidify.bot.event

import org.ntqqrev.acidify.event.ProtocolEvent
import org.ntqqrev.acidify.model.message.IncomingMessage

/**
 * High-level bot events produced asynchronously from [ProtocolEvent]s.
 *
 * Unlike [ProtocolEvent], producing a [BotEvent] may enrich raw pushes with follow-up RPCs
 * (such as querying pending group notifications) without blocking the core packet reader.
 */
public sealed interface BotEvent {
    public data class Offline(public val reason: String) : BotEvent
    public data class MessageReceive(public val message: IncomingMessage) : BotEvent
    public data class GroupJoinRequest(
        public val groupUin: Long,
        public val initiatorUin: Long,
        public val initiatorUid: String,
        public val comment: String,
    ) : BotEvent
}
