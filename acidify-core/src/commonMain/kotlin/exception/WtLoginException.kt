package org.ntqqrev.acidify.exception

public open class WtLoginException internal constructor(
    public val code: Int,
    public val tag: String,
    public val msg: String,
) : Exception("WtLogin failed with code=$code ($tag: $msg)")
