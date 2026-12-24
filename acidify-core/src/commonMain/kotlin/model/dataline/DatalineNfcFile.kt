package org.ntqqrev.acidify.model.dataline

/**
 * NFC (LAN / relay direct-connect) file notification carried by `0x211_0x7` (`sub_cmd = 2` or `10`).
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
