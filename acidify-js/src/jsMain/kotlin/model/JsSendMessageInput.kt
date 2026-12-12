package org.ntqqrev.acidify.js.model

import kotlin.js.JsExport
import kotlin.js.JsName

@JsExport
@JsName("SendMessageInput")
public external interface JsSendMessageInput {
    public val peer: JsPeerInput
    public val text: String
    public val clientSequence: Long?
    public val random: Int?
}
