package org.ntqqrev.acidify.model.file

/**
 * Group file entry.
 */
public data class GroupFileEntry(
    public val fileId: String,
    public val fileName: String,
    public val parentFolderId: String,
    public val fileSize: Long,
    public val expireTime: Long,
    public val modifiedTime: Long,
    public val uploaderUin: Long,
    public val uploadedTime: Long,
    public val downloadedTimes: Int,
)
