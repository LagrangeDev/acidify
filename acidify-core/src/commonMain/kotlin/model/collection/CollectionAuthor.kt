package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable

@Serializable
public data class CollectionAuthor(
    public val type: Int,
    public val numId: Long,
    public val strId: String,
    public val groupId: Long,
    public val groupName: String,
    public val uid: String,
)
