package org.ntqqrev.acidify.model.dataline

/**
 * Download endpoint metadata resolved via `OfflineFilleHandleSvr.pb_ftn_CMD_REQ_APPLY_DOWNLOAD-1200` (`cmd_0x346`).
 */
public data class DatalineFileDownloadInfo(
    public val url: String,
    public val downloadIp: String,
    public val downloadDomain: String,
    public val port: Int,
    public val downloadUrlPath: String,
    public val httpsDomain: String = "",
    public val httpsPort: Int = 0,
    public val downloadDns: String = "",
    public val cookie: String = "",
    public val downloadKeyHex: String = "",
    public val ipList: List<String> = emptyList(),
)
