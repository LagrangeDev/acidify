package org.ntqqrev.acidify.model.qzone

import kotlinx.serialization.Serializable

@Serializable
public data class QzoneCommentPage(
    public val totalCount: Int,
    public val comments: List<QzoneComment>,
    public val nextAttachInfo: String?,
)
