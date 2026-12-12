package org.ntqqrev.acidify.model

public data class SyncCursor(
    public val c2cCookie: String? = null,
    public val lastC2cCookie: String? = null,
    public val c2cLastMsgTime: Long = 0L,
    public val groupLastMsgTime: Long = 0L,
)
