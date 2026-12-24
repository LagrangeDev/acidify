package org.ntqqrev.acidify.model.dataline

/**
 * Optional service action metadata attached to a Dataline FTN/NFC file notification.
 */
public data class DatalineActionInfo(
    public val serviceName: String,
    public val payloadHex: String,
)
