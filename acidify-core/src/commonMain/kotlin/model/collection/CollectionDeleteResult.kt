package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable

@Serializable
public data class CollectionDeleteResult(
    public val results: List<Int>,
)
