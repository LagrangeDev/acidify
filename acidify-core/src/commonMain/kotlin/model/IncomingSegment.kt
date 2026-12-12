package org.ntqqrev.acidify.model

public sealed interface IncomingSegment {
    public data class Text(public val text: String) : IncomingSegment
    public data class Mention(public val uin: Long?, public val name: String) : IncomingSegment
    public data class Face(public val faceId: Int, public val isLarge: Boolean = false) : IncomingSegment
    public data class Reply(public val sequence: Long) : IncomingSegment
}
