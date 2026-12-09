package org.ntqqrev.acidify

import org.ntqqrev.acidify.common.MediaSource
import org.ntqqrev.acidify.common.MediaSource.Companion.toMediaSource
import org.ntqqrev.acidify.internal.service.file.*
import org.ntqqrev.acidify.internal.util.MediaSourceMetadata
import org.ntqqrev.acidify.struct.BotGroupFileSystemList


/**
 * 上传群文件
 * @param groupUin 群号
 * @param fileName 文件名
 * @param fileSource 文件数据源
 * @param parentFolderId 父文件夹 ID，默认为根目录 `/`
 * @param onProgress 上传进度回调，参数为已上传字节数和总字节数
 * @return 文件 ID
 */
suspend fun AbstractBot.uploadGroupFile(
    groupUin: Long,
    fileName: String,
    fileSource: MediaSource,
    parentFolderId: String = "/",
    onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
): String {
    val metadata = MediaSourceMetadata.from(fileSource)
    val uploadResp = client.callService(
        UploadGroupFile, UploadGroupFile.Req(
            groupUin = groupUin,
            fileName = fileName,
            fileSize = metadata.size,
            fileMd5 = metadata.md5,
            fileSha1 = metadata.sha1,
            fileTriSha1 = metadata.triSha1,
            parentFolderId = parentFolderId
        )
    )

    if (!uploadResp.fileExist) {
        client.highwayContext.uploadGroupFile(
            senderUin = uin,
            groupUin = groupUin,
            fileName = fileName,
            fileSource = fileSource,
            fileSize = metadata.size,
            fileMd5 = metadata.md5,
            md510M = metadata.md510M,
            fileId = uploadResp.fileId,
            fileKey = uploadResp.fileKey,
            checkKey = uploadResp.checkKey,
            uploadIp = uploadResp.uploadIp,
            uploadPort = uploadResp.uploadPort,
            onProgress = onProgress,
        )
    } else {
        onProgress?.invoke(metadata.size, metadata.size)
    }

    client.callService(
        BroadcastGroupFile, BroadcastGroupFile.Req(
            groupUin = groupUin, fileId = uploadResp.fileId
        )
    )

    return uploadResp.fileId
}

/**
 * 上传群文件
 * @param groupUin 群号
 * @param fileName 文件名
 * @param fileData 文件原始字节数据
 * @param parentFolderId 父文件夹 ID，默认为根目录 `/`
 * @param onProgress 上传进度回调，参数为已上传字节数和总字节数
 * @return 文件 ID
 */
suspend fun AbstractBot.uploadGroupFile(
    groupUin: Long,
    fileName: String,
    fileData: ByteArray,
    parentFolderId: String = "/",
    onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
): String = uploadGroupFile(
    groupUin = groupUin,
    fileName = fileName,
    fileSource = fileData.toMediaSource(),
    parentFolderId = parentFolderId,
    onProgress = onProgress,
)

/**
 * 上传私聊文件
 * @param friendUin 好友 QQ 号
 * @param fileName 文件名
 * @param fileSource 文件数据源
 * @param onProgress 上传进度回调，参数为已上传字节数和总字节数
 * @return 文件 ID
 */
suspend fun AbstractBot.uploadPrivateFile(
    friendUin: Long,
    fileName: String,
    fileSource: MediaSource,
    onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
): String {
    val friendUid = getUidByUin(friendUin)
    val metadata = MediaSourceMetadata.from(fileSource)
    val md510M = metadata.md510M

    val uploadResp = client.callService(
        UploadPrivateFile,
        UploadPrivateFile.Req(
            senderUid = uid,
            receiverUid = friendUid,
            fileName = fileName,
            fileSize = metadata.size,
            fileMd5 = metadata.md5,
            fileSha1 = metadata.sha1,
            md510M = md510M,
            fileTriSha1 = metadata.triSha1
        )
    )

    if (!uploadResp.fileExist) {
        client.highwayContext.uploadPrivateFile(
            receiverUin = friendUin,
            fileName = fileName,
            fileSource = fileSource,
            fileSize = metadata.size,
            fileMd5 = metadata.md5,
            fileSha1 = metadata.sha1,
            md510M = md510M,
            fileTriSha1 = metadata.triSha1,
            fileId = uploadResp.fileId,
            uploadKey = uploadResp.uploadKey,
            uploadIpAndPorts = uploadResp.ipAndPorts,
            onProgress = onProgress,
        )
    } else {
        onProgress?.invoke(metadata.size, metadata.size)
    }

    client.callService(
        BroadcastPrivateFile,
        BroadcastPrivateFile.Req(
            friendUin = friendUin,
            friendUid = friendUid,
            fileId = uploadResp.fileId,
            fileMd510M = md510M,
            fileName = fileName,
            fileSize = metadata.size,
            crcMedia = uploadResp.fileCrcMedia
        )
    )

    return uploadResp.fileId
}

/**
 * 上传私聊文件
 * @param friendUin 好友 QQ 号
 * @param fileName 文件名
 * @param fileData 文件完整字节数据
 * @param onProgress 上传进度回调，参数为已上传字节数和总字节数
 * @return 文件 ID
 */
suspend fun AbstractBot.uploadPrivateFile(
    friendUin: Long,
    fileName: String,
    fileData: ByteArray,
    onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
): String = uploadPrivateFile(
    friendUin = friendUin,
    fileName = fileName,
    fileSource = fileData.toMediaSource(),
    onProgress = onProgress,
)

/**
 * 获取私聊文件下载链接
 * @param friendUin 好友 QQ 号
 * @param fileId 文件 ID
 * @param fileHash 文件的 TriSHA1 哈希值
 * @param isSelfSend 是否是自己发送的文件，默认为 `false`
 * @return 文件下载链接
 */
suspend fun AbstractBot.getPrivateFileDownloadUrl(
    @Suppress("UNUSED_PARAMETER") friendUin: Long,
    fileId: String,
    fileHash: String,
    @Suppress("UNUSED_PARAMETER") isSelfSend: Boolean = false,
): String = client.callService(
    GetPrivateFileDownloadUrl,
    GetPrivateFileDownloadUrl.Req(
        fileUuid = fileId,
        fileHash = fileHash
    )
)

/**
 * 获取群文件下载链接
 * @param groupUin 群号
 * @param fileId 文件 ID
 * @return 文件下载链接
 */
suspend fun AbstractBot.getGroupFileDownloadUrl(
    groupUin: Long,
    fileId: String
): String = client.callService(
    GetGroupFileDownloadUrl,
    GetGroupFileDownloadUrl.Req(groupUin, fileId)
)

/**
 * 获取群文件/文件夹列表
 * @param groupUin 群号
 * @param targetDirectory 目标目录路径，默认为根目录 "/"
 * @param startIndex 起始索引，用于分页，默认为 0
 * @param limit 单页获取的最大条目数（文件与文件夹合计），默认为 100
 * @return 文件系统列表，包含当前页的文件列表、文件夹列表和是否到达末尾的标志
 */
suspend fun AbstractBot.getGroupFileList(
    groupUin: Long,
    targetDirectory: String = "/",
    startIndex: Int = 0,
    limit: Int = 100
): BotGroupFileSystemList {
    require(startIndex >= 0) { "startIndex 不能小于 0" }
    require(limit > 0) { "limit 必须大于 0" }
    val resp = client.callService(
        GetGroupFileList,
        GetGroupFileList.Req(
            groupUin = groupUin,
            targetDirectory = targetDirectory,
            startIndex = startIndex,
            batchSize = limit
        )
    )
    return BotGroupFileSystemList(
        files = resp.files,
        folders = resp.folders,
        isEnd = resp.isEnd
    )
}

/**
 * 重命名群文件
 * @param groupUin 群号
 * @param fileId 文件 ID
 * @param parentFolderId 父文件夹 ID
 * @param newFileName 新文件名
 */
suspend fun AbstractBot.renameGroupFile(
    groupUin: Long,
    fileId: String,
    parentFolderId: String,
    newFileName: String
) = client.callService(
    RenameGroupFile,
    RenameGroupFile.Req(
        groupUin = groupUin,
        fileId = fileId,
        parentFolderId = parentFolderId,
        newFileName = newFileName
    )
)

/**
 * 移动群文件
 * @param groupUin 群号
 * @param fileId 文件 ID
 * @param parentFolderId 父文件夹 ID
 * @param targetFolderId 目标文件夹 ID
 */
suspend fun AbstractBot.moveGroupFile(
    groupUin: Long,
    fileId: String,
    parentFolderId: String,
    targetFolderId: String
) = client.callService(
    MoveGroupFile,
    MoveGroupFile.Req(
        groupUin = groupUin,
        fileId = fileId,
        parentFolderId = parentFolderId,
        targetFolderId = targetFolderId
    )
)

/**
 * 删除群文件
 * @param groupUin 群号
 * @param fileId 文件 ID
 */
suspend fun AbstractBot.deleteGroupFile(
    groupUin: Long,
    fileId: String
) = client.callService(
    DeleteGroupFile,
    DeleteGroupFile.Req(groupUin, fileId)
)

/**
 * 转存群文件为永久文件
 * @param groupUin 群号
 * @param fileId 文件 ID
 */
suspend fun AbstractBot.persistGroupFile(
    groupUin: Long,
    fileId: String
) = client.callService(
    PersistGroupFile,
    PersistGroupFile.Req(groupUin, fileId)
)

/**
 * 创建群文件夹
 * @param groupUin 群号
 * @param folderName 文件夹名称
 * @return 文件夹 ID
 */
suspend fun AbstractBot.createGroupFolder(
    groupUin: Long,
    folderName: String
): String = client.callService(
    CreateGroupFolder,
    CreateGroupFolder.Req(groupUin, folderName)
).folderId

/**
 * 重命名群文件夹
 * @param groupUin 群号
 * @param folderId 文件夹 ID
 * @param newFolderName 新文件夹名称
 */
suspend fun AbstractBot.renameGroupFolder(
    groupUin: Long,
    folderId: String,
    newFolderName: String
) = client.callService(
    RenameGroupFolder,
    RenameGroupFolder.Req(groupUin, folderId, newFolderName)
)

/**
 * 删除群文件夹
 * @param groupUin 群号
 * @param folderId 文件夹 ID
 */
suspend fun AbstractBot.deleteGroupFolder(
    groupUin: Long,
    folderId: String
) = client.callService(
    DeleteGroupFolder,
    DeleteGroupFolder.Req(groupUin, folderId)
)
