package org.ntqqrev.acidify.model.qzone

import kotlinx.serialization.Serializable

@Serializable
public data class QzoneUser(
    public val uin: Long,
    public val uid: String,
    public val nickname: String,
)
