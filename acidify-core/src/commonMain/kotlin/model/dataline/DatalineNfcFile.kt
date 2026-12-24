package org.ntqqrev.acidify.model.dataline

/**
 * NFC (LAN direct-connect) file notification carried by `0x211_0x7` (`sub_cmd = 2` or `10`).
 *
 * When no receiver connects over LAN before the sender's `WaitConnectTimeout`, the sender
 * automatically uploads the file to FTN and sends a `sub_cmd = 1` ([DatalineFtnFile]) notification
 * sharing the same [sessionId]. Consumers can correlate or upgrade entries in place by [sessionId].
 *
 * @property urlNotify Hex-encoded raw `url_notify` bytes from `NFCNotify` field 6.
 * @property tokenKey Hex-encoded 16-byte TEA key from `NFCNotify` field 7.
 */
public data class DatalineNfcFile(
    public val sessionId: Long,
    public val fileName: String,
    public val fileSize: Long,
    public val fileMd5: String,
    public val ip: String,
    public val port: Int,
    public val urlNotify: String,
    public val tokenKey: String,
    public val isThumb: Boolean = false,
    public val groupId: Int = 0,
    public val groupSize: Int = 0,
    public val groupIndex: Int = 0,
    public val actionInfo: DatalineActionInfo? = null,
)
