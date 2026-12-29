package org.ntqqrev.acidify.model.qzone

import kotlinx.serialization.Serializable

@Serializable
public data class QzoneFeedDetail(
    public val feed: QzoneFeed?,
    public val nextAttachInfo: String?,
)
