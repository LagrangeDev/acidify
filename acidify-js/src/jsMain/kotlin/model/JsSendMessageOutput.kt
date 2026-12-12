package org.ntqqrev.acidify.js.model

import kotlin.js.JsExport
import kotlin.js.JsName

@JsExport
@JsName("SendMessageOutput")
public class JsSendMessageOutput(
    public val sequence: Long,
    public val sendTime: Long,
    public val forwardResId: String?,
)
