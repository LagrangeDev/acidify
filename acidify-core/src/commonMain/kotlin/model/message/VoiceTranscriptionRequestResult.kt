package org.ntqqrev.acidify.model.message

/**
 * Result returned after submitting a voice transcription request.
 *
 * When the server already has a cached transcript, [text] is populated immediately and no
 * subsequent [org.ntqqrev.acidify.event.ProtocolEvent.VoiceTranscribed] push may follow.
 * Otherwise [text] is `null`, and the transcript is delivered asynchronously via
 * [org.ntqqrev.acidify.event.ProtocolEvent.VoiceTranscribed].
 */
public data class VoiceTranscriptionRequestResult(
    public val requestId: Long,
    public val fileId: String,
    public val text: String? = null,
)
