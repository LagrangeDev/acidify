package org.ntqqrev.acidify.exception

public class UrlSignException(
    msg: String,
    public val code: Int,
) : Exception("$msg ($code)")
