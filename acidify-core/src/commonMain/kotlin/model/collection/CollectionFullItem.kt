package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable

@Serializable
public data class CollectionFullItem(
    public val item: CollectionItem?,
    public val content: CollectionContent?,
)
