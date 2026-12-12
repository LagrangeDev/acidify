package org.ntqqrev.acidify

import kotlinx.coroutines.channels.BufferOverflow

/**
 * Backpressure configuration for the decoded [org.ntqqrev.acidify.event.ProtocolEvent] stream.
 */
public data class EventBufferConfig(
    public val extraCapacity: Int = 256,
    public val onOverflow: BufferOverflow = BufferOverflow.SUSPEND,
)
