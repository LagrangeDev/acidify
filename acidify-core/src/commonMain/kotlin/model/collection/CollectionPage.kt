package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable

@Serializable
public data class CollectionPage(
    public val items: List<CollectionItem>,
    public val totalCount: Int,
    public val hasMore: Boolean,
    public val nextStartTime: Long?,
)
