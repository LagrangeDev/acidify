package org.ntqqrev.acidify.bot.message

import org.ntqqrev.acidify.model.message.OutgoingSegment

@BotMessageDsl
public class OutgoingMessageBuilder {
    private val segmentsMut = mutableListOf<OutgoingSegment>()

    public val segments: List<OutgoingSegment>
        get() = segmentsMut.toList()

    public fun text(content: String) {
        segmentsMut += OutgoingSegment.Text(content)
    }

    public fun mention(uin: Long?, name: String) {
        segmentsMut += OutgoingSegment.Mention(uin, name)
    }

    public fun face(faceId: Int, isLarge: Boolean = false) {
        segmentsMut += OutgoingSegment.Face(faceId, isLarge)
    }

    public fun reply(sequence: Long) {
        segmentsMut += OutgoingSegment.Reply(sequence)
    }
}
