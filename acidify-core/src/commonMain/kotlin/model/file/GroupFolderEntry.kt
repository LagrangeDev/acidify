package org.ntqqrev.acidify.model.file

/**
 * Group folder entry.
 */
public data class GroupFolderEntry(
    public val folderId: String,
    public val parentFolderId: String,
    public val folderName: String,
    public val createTime: Long,
    public val modifiedTime: Long,
    public val creatorUin: Long,
    public val totalFileCount: Int,
)
