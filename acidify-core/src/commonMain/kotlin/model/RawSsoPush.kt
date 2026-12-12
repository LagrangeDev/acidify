package org.ntqqrev.acidify.model

/**
 * Unparsed server-initiated SSO push frame.
 */
public class RawSsoPush(
    public val command: String,
    public val sequence: Int,
    public val payload: ByteArray,
)
