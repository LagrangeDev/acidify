package org.ntqqrev.acidify.exception

public class UnstableNetworkException(
    tag: String,
    msg: String,
    public val manualVerifyUrl: String,
) : WtLoginException(code = 237, tag = tag, msg = msg)
