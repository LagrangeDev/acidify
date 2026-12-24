package org.ntqqrev.acidify.model.dataline

/**
 * Download endpoint metadata resolved via `OfflineFilleHandleSvr.pb_ftn_CMD_REQ_APPLY_DOWNLOAD-1200` (`cmd_0x346`).
 *
 * When the server omits `downloadUrl` (`f50`), [downloadUrlPath] falls back to `/?rkey=<downloadKeyHex>`
 * matching NTQQ `FTNDownloadTask::OnRequestFTN`. If [cookie] is non-empty and the CDN requires it,
 * pass HTTP header `Cookie: FTN5K=<cookie>`.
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
