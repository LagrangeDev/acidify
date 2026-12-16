package org.ntqqrev.acidify.milky.api.handler

import org.ntqqrev.acidify.milky.api.MilkyApiException
import org.ntqqrev.acidify.milky.api.define
import org.ntqqrev.acidify.milky.transform.toMilkyEntity
import org.ntqqrev.acidify.model.file.GroupFileEntry
import org.ntqqrev.acidify.model.file.GroupFolderEntry
import org.ntqqrev.milky.*

private const val MAX_GROUP_FILE_PAGES: Int = 200

internal val UploadPrivateFile = ApiEndpoint.UploadPrivateFile.define {
    val source = resolveUri(it.fileUri)
    val fileId = bot.getFriend(it.userId)?.uploadFile(
        fileName = it.fileName,
        source = source,
    ) ?: bot.client.files.uploadPrivateFile(
        friendUin = it.userId,
        fileName = it.fileName,
        source = source,
    )
    UploadPrivateFileOutput(fileId)
}

internal val UploadGroupFile = ApiEndpoint.UploadGroupFile.define {
    val group = bot.getGroup(it.groupId)
        ?: throw MilkyApiException(-404, "Group not found")
    val fileId = group.uploadFile(
        fileName = it.fileName,
        source = resolveUri(it.fileUri),
        parentFolderId = it.parentFolderId,
    )
    UploadGroupFileOutput(fileId)
}

internal val GetPrivateFileDownloadUrl = ApiEndpoint.GetPrivateFileDownloadUrl.define {
    val url = bot.client.files.getPrivateFileDownloadUrl(
        friendUin = it.userId,
        fileId = it.fileId,
        fileHash = it.fileHash,
    )
    GetPrivateFileDownloadUrlOutput(url)
}

internal val GetGroupFileDownloadUrl = ApiEndpoint.GetGroupFileDownloadUrl.define {
    val url = bot.client.files.getGroupFileDownloadUrl(it.groupId, it.fileId)
    GetGroupFileDownloadUrlOutput(url)
}

internal val GetGroupFiles = ApiEndpoint.GetGroupFiles.define {
    var isEnd = false
    var currentIndex = 0
    var pageCount = 0
    val batchSize = 100
    val seenFileIds = HashSet<String>()
    val seenFolderIds = HashSet<String>()
    val allFiles = mutableListOf<GroupFileEntry>()
    val allFolders = mutableListOf<GroupFolderEntry>()
    while (!isEnd && pageCount < MAX_GROUP_FILE_PAGES) {
        val resp = bot.client.files.listGroupFiles(
            groupUin = it.groupId,
            parentFolderId = it.parentFolderId,
            startIndex = currentIndex,
            limit = batchSize,
        )
        var addedInPage = 0
        for (file in resp.files) {
            if (seenFileIds.add(file.fileId)) {
                allFiles += file
                addedInPage++
            }
        }
        for (folder in resp.folders) {
            if (seenFolderIds.add(folder.folderId)) {
                allFolders += folder
                addedInPage++
            }
        }
        isEnd = resp.isEnd || addedInPage == 0
        currentIndex += (resp.files.size + resp.folders.size).coerceAtLeast(batchSize)
        pageCount++
    }
    GetGroupFilesOutput(
        files = allFiles.map { file -> file.toMilkyEntity(it.groupId) },
        folders = allFolders.map { folder -> folder.toMilkyEntity(it.groupId) },
    )
}

internal val MoveGroupFile = ApiEndpoint.MoveGroupFile.define {
    bot.client.files.moveGroupFile(it.groupId, it.fileId, it.parentFolderId, it.targetFolderId)
    MoveGroupFileOutput()
}

internal val RenameGroupFile = ApiEndpoint.RenameGroupFile.define {
    bot.client.files.renameGroupFile(it.groupId, it.fileId, it.parentFolderId, it.newFileName)
    RenameGroupFileOutput()
}

internal val DeleteGroupFile = ApiEndpoint.DeleteGroupFile.define {
    bot.client.files.deleteGroupFile(it.groupId, it.fileId)
    DeleteGroupFileOutput()
}

internal val PersistGroupFile = ApiEndpoint.PersistGroupFile.define {
    bot.client.files.persistGroupFile(it.groupId, it.fileId)
    PersistGroupFileOutput()
}

internal val CreateGroupFolder = ApiEndpoint.CreateGroupFolder.define {
    val folderId = bot.client.files.createGroupFolder(it.groupId, it.folderName)
    CreateGroupFolderOutput(folderId)
}

internal val RenameGroupFolder = ApiEndpoint.RenameGroupFolder.define {
    bot.client.files.renameGroupFolder(it.groupId, it.folderId, it.newFolderName)
    RenameGroupFolderOutput()
}

internal val DeleteGroupFolder = ApiEndpoint.DeleteGroupFolder.define {
    bot.client.files.deleteGroupFolder(it.groupId, it.folderId)
    DeleteGroupFolderOutput()
}

