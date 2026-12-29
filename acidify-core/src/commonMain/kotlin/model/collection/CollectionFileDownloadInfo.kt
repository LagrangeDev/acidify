package org.ntqqrev.acidify.model.collection

import kotlinx.serialization.Serializable

@Serializable
public data class CollectionFileDownloadInfo(
    public val url: String,
    public val cookie: String,
    public val cookieName: String,
    public val cookieValue: String,
    public val downloadHost: String,
    public val downloadPort: Int,
    public val isHttps: Boolean,
)
