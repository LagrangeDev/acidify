package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable

@Serializable
public data class CollectionPicInfo(
    public val uri: String,
    public val md5: String,
    public val sha1: String,
    public val name: String,
    public val note: String,
    public val width: Int,
    public val height: Int,
    public val size: Int,
    public val type: Int,
    public val owner: CollectionAuthor?,
    public val picId: String,
)
