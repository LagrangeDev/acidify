package org.ntqqrev.acidify.js.model

import kotlin.js.JsExport
import kotlin.js.JsName

@JsExport
@JsName("RecallMessageInput")
public external interface JsRecallMessageInput {
    public val peer: JsPeerInput
    public val sequence: Long
    public val clientSequence: Long?
    public val random: Int?
    public val timestamp: Long?
}
