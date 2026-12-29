package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable

@Serializable
public data class CollectionFileInfo(
    public val src: Int,
    public val uid: Long,
    public val bid: Int,
    public val fid: String,
    public val name: String,
    public val size: Long,
    public val md5: String,
    public val sha1: String,
    public val category: Int,
    public val ntUid: String,
)
