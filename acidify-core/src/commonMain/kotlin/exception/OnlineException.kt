package org.ntqqrev.acidify.exception

public class OnlineException internal constructor(
    public val systemMsg: String,
) : Exception("Client online failed: $systemMsg")
