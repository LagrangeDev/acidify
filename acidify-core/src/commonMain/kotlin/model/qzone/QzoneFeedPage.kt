package org.ntqqrev.acidify.model.qzone

import kotlinx.serialization.Serializable

@Serializable
public data class QzoneFeedPage(
    public val feeds: List<QzoneFeed>,
    public val nextCursor: Cursor?,
) {
    @Serializable
    public data class Cursor(
        public val attachInfo: String,
        public val refreshId: String? = null,
    )
}
