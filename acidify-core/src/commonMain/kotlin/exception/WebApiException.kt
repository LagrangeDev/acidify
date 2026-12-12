package org.ntqqrev.acidify.exception

public class WebApiException internal constructor(
    msg: String,
    public val statusCode: Int,
) : Exception("$msg ($statusCode)")
