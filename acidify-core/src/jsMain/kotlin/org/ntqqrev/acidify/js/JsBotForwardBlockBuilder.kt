package org.ntqqrev.acidify.js

import org.ntqqrev.acidify.message.BotOutgoingMessageBuilder
import kotlin.time.Clock

@JsExport
@JsName("BotForwardBlockBuilder")
@AcidifyJsWrapper
class JsBotForwardBlockBuilder internal constructor(
    val underlying: BotOutgoingMessageBuilder.Forward
) {
    var title: String?
        get() = underlying.title
        set(value) {
            underlying.title = value
        }

    var preview: Array<String>?
        get() = underlying.preview?.toTypedArray()
        set(value) {
            underlying.preview = value?.toList()
        }

    var summary: String?
        get() = underlying.summary
        set(value) {
            underlying.summary = value
        }

    var prompt: String?
        get() = underlying.prompt
        set(value) {
            underlying.prompt = value
        }

    fun node(
        senderUin: Long,
        senderName: String,
        block: (JsBotOutgoingMessageBuilder) -> Unit,
        timestamp: Long = Clock.System.now().epochSeconds
    ) {
        underlying.node(
            senderUin,
            senderName,
            timestamp,
        ) {
            val b = JsBotOutgoingMessageBuilder(this)
            block(b)
        }
    }
}