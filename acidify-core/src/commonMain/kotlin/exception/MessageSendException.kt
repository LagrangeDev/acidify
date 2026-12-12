package org.ntqqrev.acidify.exception

public class MessageSendException internal constructor(
    public val resultCode: Int,
    public val errorMessage: String,
) : Exception("Message sending failed with code $resultCode: $errorMessage")
