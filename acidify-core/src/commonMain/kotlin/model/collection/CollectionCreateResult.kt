package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable

@Serializable
public data class CollectionCreateResult(
    public val cid: String,
    public val modifyTime: Long,
    public val shareUrl: String = "",
)
