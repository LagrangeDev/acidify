package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.message.ForwardedMessage

@JsExport
@JsName("ForwardedMessage")
public class JsForwardedMessage internal constructor(
    public val sequence: Long,
    public val senderName: String,
    public val avatarUrl: String,
    public val timestamp: Long,
    public val segments: Array<JsIncomingSegment>,
)

internal fun ForwardedMessage.toJs(): JsForwardedMessage = JsForwardedMessage(
    sequence = sequence,
    senderName = senderName,
    avatarUrl = avatarUrl,
    timestamp = timestamp,
    segments = segments.map { it.toJs() }.toTypedArray(),
)
