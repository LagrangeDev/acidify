package org.ntqqrev.acidify.model

public sealed interface OutgoingSegment {
    public data class Text(public val text: String) : OutgoingSegment
    public data class Mention(public val uin: Long?, public val name: String) : OutgoingSegment
    public data class Face(public val faceId: Int, public val isLarge: Boolean = false) : OutgoingSegment
    public data class Reply(public val sequence: Long) : OutgoingSegment
}
