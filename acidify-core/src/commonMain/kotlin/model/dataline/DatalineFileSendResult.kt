package org.ntqqrev.acidify.model.dataline

/**
 * Result returned when uploading and sending a Dataline FTN file (`0x211_0x7`, `sub_cmd = 1`).
 */
public data class DatalineFileSendResult(
    public val sessionId: Long,
    public val fileId: String,
    public val fileName: String,
    public val fileSize: Long,
    public val fileMd5: String,
    public val sequence: Long,
    public val sendTime: Long,
    public val instantUpload: Boolean = false,
)
