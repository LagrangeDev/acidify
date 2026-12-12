package org.ntqqrev.acidify.milky.api

public class MilkyApiException(
    public val retcode: Int,
    public override val message: String?,
) : Exception()
