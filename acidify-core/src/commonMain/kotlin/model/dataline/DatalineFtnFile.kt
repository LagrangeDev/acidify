package org.ntqqrev.acidify.model.dataline

/**
 * FTN (cloud/offline relay) file notification carried by `0x211_0x7` (`sub_cmd = 1` or `9`).
 */
public data class DatalineFtnFile(
    public val sessionId: Long,
    public val fileName: String,
    public val fileId: String,
    public val fileSize: Long,
    public val fileMd5: String,
    public val fileKey: String,
    public val isThumb: Boolean = false,
    public val groupId: Int = 0,
    public val groupSize: Int = 0,
    public val groupIndex: Int = 0,
    public val batchId: Int = 0,
    public val groupFlag: Int = 0,
    public val actionInfo: DatalineActionInfo? = null,
)
