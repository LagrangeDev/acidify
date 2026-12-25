package org.ntqqrev.acidify.model.dataline

/**
 * Result returned when sending a Dataline text or face message (`0x211_0x7`, `sub_cmd = 4`).
 */
public data class DatalineSendResult(
    public val sessionId: Long,
    public val sequence: Long,
    public val sendTime: Long,
    public val packetCount: Int = 1,
)
