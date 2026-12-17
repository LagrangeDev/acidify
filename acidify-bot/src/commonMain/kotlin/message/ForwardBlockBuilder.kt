package org.ntqqrev.acidify.bot.message

import org.ntqqrev.acidify.model.message.OutgoingSegment
import kotlin.time.Clock

/**
 * DSL builder for constructing merged forward message nodes ([OutgoingSegment.Forward.Node]).
 */
@BotMessageDsl
public class ForwardBlockBuilder {
    private val nodesMut = mutableListOf<OutgoingSegment.Forward.Node>()

    public val nodes: List<OutgoingSegment.Forward.Node>
        get() = nodesMut.toList()

    public var title: String? = null
    public var preview: List<String>? = null
    public var summary: String? = null
    public var prompt: String? = null

    public fun node(
        senderUin: Long,
        senderName: String,
        timestamp: Long = Clock.System.now().epochSeconds,
        senderUid: String? = null,
        avatarUrl: String? = null,
        sourceGroupUin: Long? = null,
        sequence: Long? = null,
        block: OutgoingMessageBuilder.() -> Unit,
    ) {
        val builder = OutgoingMessageBuilder().apply(block)
        nodesMut += OutgoingSegment.Forward.Node(
            senderUin = senderUin,
            senderName = senderName,
            segments = builder.segments,
            timestamp = timestamp,
            senderUid = senderUid,
            avatarUrl = avatarUrl,
            sourceGroupUin = sourceGroupUin,
            sequence = sequence,
        )
    }
}
