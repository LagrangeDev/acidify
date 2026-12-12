package org.ntqqrev.acidify.model

/**
 * Raw response returned by an SSO request.
 */
public class SsoResponse(
    public val retCode: Int,
    public val command: String,
    public val response: ByteArray,
    public val sequence: Int,
    public val extra: String? = null,
)
