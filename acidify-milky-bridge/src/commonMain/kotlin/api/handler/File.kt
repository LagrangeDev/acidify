package org.ntqqrev.acidify.milky.api.handler

import org.ntqqrev.acidify.milky.api.MilkyApiException
import org.ntqqrev.acidify.milky.api.MilkyApiHandler
import org.ntqqrev.acidify.milky.api.define
import org.ntqqrev.acidify.milky.transform.toMilkyEntity
import org.ntqqrev.acidify.model.file.GroupFileEntry
import org.ntqqrev.acidify.model.file.GroupFolderEntry
import org.ntqqrev.milky.*

internal val UploadPrivateFile: MilkyApiHandler<UploadPrivateFileInput, UploadPrivateFileOutput> =
    ApiEndpoint.UploadPrivateFile.define {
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

internal val UploadGroupFile: MilkyApiHandler<UploadGroupFileInput, UploadGroupFileOutput> =
    ApiEndpoint.UploadGroupFile.define {
        val group = bot.getGroup(it.groupId)
            ?: throw MilkyApiException(-404, "Group not found")
        val fileId = group.uploadFile(
            fileName = it.fileName,
            source = resolveUri(it.fileUri),
            parentFolderId = it.parentFolderId,
        )
        UploadGroupFileOutput(fileId)
    }

internal val GetPrivateFileDownloadUrl: MilkyApiHandler<GetPrivateFileDownloadUrlInput, GetPrivateFileDownloadUrlOutput> =
    ApiEndpoint.GetPrivateFileDownloadUrl.define {
        val url = bot.client.files.getPrivateFileDownloadUrl(
            friendUin = it.userId,
            fileId = it.fileId,
            fileHash = it.fileHash,
        )
        GetPrivateFileDownloadUrlOutput(url)
    }

internal val GetGroupFileDownloadUrl: MilkyApiHandler<GetGroupFileDownloadUrlInput, GetGroupFileDownloadUrlOutput> =
    ApiEndpoint.GetGroupFileDownloadUrl.define {
        val url = bot.client.files.getGroupFileDownloadUrl(it.groupId, it.fileId)
        GetGroupFileDownloadUrlOutput(url)
    }

internal val GetGroupFiles: MilkyApiHandler<GetGroupFilesInput, GetGroupFilesOutput> =
    ApiEndpoint.GetGroupFiles.define {
        var isEnd = false
        var currentIndex = 0
        val batchSize = 100
        val allFiles = mutableListOf<GroupFileEntry>()
        val allFolders = mutableListOf<GroupFolderEntry>()
        while (!isEnd) {
            val resp = bot.client.files.listGroupFiles(
                groupUin = it.groupId,
                parentFolderId = it.parentFolderId,
                startIndex = currentIndex,
                limit = batchSize,
            )
            allFiles += resp.files
            allFolders += resp.folders
            isEnd = resp.isEnd || (resp.files.isEmpty() && resp.folders.isEmpty())
            currentIndex += batchSize
        }
        GetGroupFilesOutput(
            files = allFiles.map { file -> file.toMilkyEntity(it.groupId) },
            folders = allFolders.map { folder -> folder.toMilkyEntity(it.groupId) },
        )
    }

internal val MoveGroupFile: MilkyApiHandler<MoveGroupFileInput, MoveGroupFileOutput> =
    ApiEndpoint.MoveGroupFile.define {
        bot.client.files.moveGroupFile(it.groupId, it.fileId, it.parentFolderId, it.targetFolderId)
        MoveGroupFileOutput()
    }

internal val RenameGroupFile: MilkyApiHandler<RenameGroupFileInput, RenameGroupFileOutput> =
    ApiEndpoint.RenameGroupFile.define {
        bot.client.files.renameGroupFile(it.groupId, it.fileId, it.parentFolderId, it.newFileName)
        RenameGroupFileOutput()
    }

internal val DeleteGroupFile: MilkyApiHandler<DeleteGroupFileInput, DeleteGroupFileOutput> =
    ApiEndpoint.DeleteGroupFile.define {
        bot.client.files.deleteGroupFile(it.groupId, it.fileId)
        DeleteGroupFileOutput()
    }

internal val PersistGroupFile: MilkyApiHandler<PersistGroupFileInput, PersistGroupFileOutput> =
    ApiEndpoint.PersistGroupFile.define {
        bot.client.files.persistGroupFile(it.groupId, it.fileId)
        PersistGroupFileOutput()
    }

internal val CreateGroupFolder: MilkyApiHandler<CreateGroupFolderInput, CreateGroupFolderOutput> =
    ApiEndpoint.CreateGroupFolder.define {
        val folderId = bot.client.files.createGroupFolder(it.groupId, it.folderName)
        CreateGroupFolderOutput(folderId)
    }

internal val RenameGroupFolder: MilkyApiHandler<RenameGroupFolderInput, RenameGroupFolderOutput> =
    ApiEndpoint.RenameGroupFolder.define {
        bot.client.files.renameGroupFolder(it.groupId, it.folderId, it.newFolderName)
        RenameGroupFolderOutput()
    }

internal val DeleteGroupFolder: MilkyApiHandler<DeleteGroupFolderInput, DeleteGroupFolderOutput> =
    ApiEndpoint.DeleteGroupFolder.define {
        bot.client.files.deleteGroupFolder(it.groupId, it.folderId)
        DeleteGroupFolderOutput()
    }
