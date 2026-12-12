package org.ntqqrev.acidify.js.model

@JsExport
@JsName("SendMessageInput")
public external interface JsSendMessageInput {
    public val peer: JsPeerInput
    public val text: String?
    public val segments: Array<JsOutgoingSegmentInput>?
    public val clientSequence: Long?
    public val random: Int?
    public val onProgress: ((Long, Long) -> Unit)?
}
