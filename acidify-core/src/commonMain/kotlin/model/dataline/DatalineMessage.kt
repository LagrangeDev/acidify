package org.ntqqrev.acidify.model.dataline

import org.ntqqrev.acidify.model.message.IncomingSegment

/**
 * Decoded cross-device message from another logged-in device of the current account
 * (e.g. "我的手机", "我的Pad", "我的电脑"), carried over `0x211_0x7` (`type = 529`, `c2c_cmd = 7`).
 */
public data class DatalineMessage(
    public val peerDevice: DatalineDeviceType,
    public val peerUid: String,
    public val isSelfSend: Boolean,
    public val subCmd: Int,
    public val header: DatalineHeader,
    public val sequence: Long,
    public val clientSequence: Long,
    public val timestamp: Long,
    public val random: Int,
    public val messageUid: Long,
    public val sessionId: Long = 0L,
    public val segments: List<IncomingSegment> = emptyList(),
    public val ftnFiles: List<DatalineFtnFile> = emptyList(),
    public val nfcFiles: List<DatalineNfcFile> = emptyList(),
    public val isThumb: Boolean = false,
)
