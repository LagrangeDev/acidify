package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable

@Serializable
public data class CollectionUserInfo(
    public val totalSpace: Long,
    public val usedSpace: Long,
)
