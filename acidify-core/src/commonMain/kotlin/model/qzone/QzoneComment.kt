package org.ntqqrev.acidify.model.qzone

import kotlinx.serialization.Serializable

@Serializable
public data class QzoneComment(
    public val id: String,
    public val author: QzoneUser,
    public val content: List<QzoneContentPart>,
    public val time: Long,
    public val replyTo: QzoneUser?,
    public val replies: List<QzoneComment>,
    public val replyCount: Int = replies.size,
    public val clientKey: String = "",
) {
    public fun toRef(): Ref = Ref(
        id = id,
        author = author,
        time = time,
        clientKey = clientKey,
    )

    @Serializable
    public data class Ref(
        public val id: String,
        public val author: QzoneUser? = null,
        public val time: Long = 0,
        public val clientKey: String = "",
    )
}
