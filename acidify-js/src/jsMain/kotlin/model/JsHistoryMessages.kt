package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.message.HistoryMessages

@JsExport
@JsName("HistoryMessages")
public class JsHistoryMessages internal constructor(
    public val messages: Array<JsIncomingMessage>,
    public val nextStartSequence: Long?,
)

internal fun HistoryMessages.toJs(): JsHistoryMessages = JsHistoryMessages(
    messages = messages.map { it.toJs() }.toTypedArray(),
    nextStartSequence = nextStartSequence,
)
