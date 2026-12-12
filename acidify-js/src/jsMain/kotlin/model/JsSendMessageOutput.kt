package org.ntqqrev.acidify.js.model

@JsExport
@JsName("SendMessageOutput")
public class JsSendMessageOutput(
    public val sequence: Long,
    public val sendTime: Long,
    public val forwardResId: String?,
)
