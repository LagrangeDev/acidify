package org.ntqqrev.acidify.model.qzone

import kotlinx.serialization.Serializable

@Serializable
public data class QzoneReplyPage(
    public val totalCount: Int,
    public val replies: List<QzoneComment>,
    public val nextAttachInfo: String?,
)
