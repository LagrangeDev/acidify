package org.ntqqrev.acidify.exception

public class ServiceException internal constructor(
    public val cmd: String,
    public val retCode: Int,
    public val extra: String,
) : Exception("Service ($cmd) call failed with code $retCode: $extra")
