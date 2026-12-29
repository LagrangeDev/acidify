package org.ntqqrev.acidify.model.qzone

import kotlinx.serialization.Serializable

@Serializable
public data class QzoneContentPart(
    public val type: Int,
    public val content: String,
    public val name: String,
    public val url: String,
    public val uin: Long,
)
