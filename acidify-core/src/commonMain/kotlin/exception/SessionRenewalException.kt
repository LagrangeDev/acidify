package org.ntqqrev.acidify.exception

public class SessionRenewalException internal constructor(
    public val code: Int,
    public val tag: String,
    public val msg: String,
    public val unusualSig: ByteArray? = null,
) : Exception("Session renewal failed with code=$code ($tag: $msg)")
