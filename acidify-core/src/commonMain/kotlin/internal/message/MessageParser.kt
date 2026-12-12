package org.ntqqrev.acidify.internal.message

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.proto.message.CommonMessage
import org.ntqqrev.acidify.model.message.ForwardedMessage
import org.ntqqrev.acidify.model.message.IncomingMessage

internal object MessageParser {
    internal suspend fun parseIncoming(
        client: AcidifyClient<*>,
        raw: CommonMessage,
    ): IncomingMessage? = parseIncomingMessage(client, raw)

    internal suspend fun parseForwarded(
        client: AcidifyClient<*>,
        raw: CommonMessage,
    ): ForwardedMessage? = parseForwardedMessage(client, raw)
}
