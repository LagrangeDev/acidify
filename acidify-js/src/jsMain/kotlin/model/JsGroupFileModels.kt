package org.ntqqrev.acidify.js.model

import org.ntqqrev.acidify.model.file.GroupFileEntry
import org.ntqqrev.acidify.model.file.GroupFileSystemList
import org.ntqqrev.acidify.model.file.GroupFolderEntry

@JsExport
@JsName("GroupFileEntry")
public class JsGroupFileEntry internal constructor(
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

@JsExport
@JsName("GroupFolderEntry")
public class JsGroupFolderEntry internal constructor(
    public val folderId: String,
    public val parentFolderId: String,
    public val folderName: String,
    public val createTime: Long,
    public val modifiedTime: Long,
    public val creatorUin: Long,
    public val totalFileCount: Int,
)

@JsExport
@JsName("GroupFileSystemList")
public class JsGroupFileSystemList internal constructor(
    public val files: Array<JsGroupFileEntry>,
    public val folders: Array<JsGroupFolderEntry>,
    public val isEnd: Boolean,
)

internal fun GroupFileEntry.toJs(): JsGroupFileEntry = JsGroupFileEntry(
    fileId = fileId,
    fileName = fileName,
    parentFolderId = parentFolderId,
    fileSize = fileSize,
    expireTime = expireTime,
    modifiedTime = modifiedTime,
    uploaderUin = uploaderUin,
    uploadedTime = uploadedTime,
    downloadedTimes = downloadedTimes,
)

internal fun GroupFolderEntry.toJs(): JsGroupFolderEntry = JsGroupFolderEntry(
    folderId = folderId,
    parentFolderId = parentFolderId,
    folderName = folderName,
    createTime = createTime,
    modifiedTime = modifiedTime,
    creatorUin = creatorUin,
    totalFileCount = totalFileCount,
)

internal fun GroupFileSystemList.toJs(): JsGroupFileSystemList = JsGroupFileSystemList(
    files = files.map { it.toJs() }.toTypedArray(),
    folders = folders.map { it.toJs() }.toTypedArray(),
    isEnd = isEnd,
)
