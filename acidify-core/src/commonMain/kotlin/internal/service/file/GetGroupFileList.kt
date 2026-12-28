package org.ntqqrev.acidify.internal.service.file

import org.ntqqrev.acidify.internal.proto.oidb.GroupFileListReq
import org.ntqqrev.acidify.internal.proto.oidb.GroupFileListReqBody
import org.ntqqrev.acidify.internal.proto.oidb.GroupFileListResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.file.GroupFileEntry
import org.ntqqrev.acidify.model.file.GroupFolderEntry

internal object GetGroupFileList : OidbService<GetGroupFileList.Req, GetGroupFileList.Resp>(0x6d8, 1, true) {
    class Req(
        val groupUin: Long,
        val targetDirectory: String,
        val startIndex: Int,
        val batchSize: Int,
    )

    class Resp(
        val files: List<GroupFileEntry>,
        val folders: List<GroupFolderEntry>,
        val isEnd: Boolean,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray =
        GroupFileListReq(
            listReq = GroupFileListReqBody(
                groupUin = payload.groupUin,
                appId = 7,
                targetDirectory = payload.targetDirectory,
                fileCount = payload.batchSize,
                sortBy = 1,
                startIndex = payload.startIndex,
                sortOrder = 2,
                showOnlineDocFolder = 0,
            ),
        ).pbEncode()

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): Resp {
        val resp = payload.pbDecode<GroupFileListResp>().listResp
        checkRetCode(resp.retCode)

        val files = mutableListOf<GroupFileEntry>()
        val folders = mutableListOf<GroupFolderEntry>()

        resp.items.forEach { item ->
            when (item.type) {
                1 -> {
                    val fileInfo = item.fileInfo
                    files += GroupFileEntry(
                        fileId = fileInfo.fileId,
                        fileName = fileInfo.fileName,
                        parentFolderId = fileInfo.parentDirectory,
                        fileSize = fileInfo.fileSize,
                        expireTime = fileInfo.expireTime,
                        modifiedTime = fileInfo.modifiedTime,
                        uploaderUin = fileInfo.uploaderUin,
                        uploadedTime = fileInfo.uploadedTime,
                        downloadedTimes = fileInfo.downloadedTimes,
                    )
                }

                2 -> {
                    val folderInfo = item.folderInfo
                    folders += GroupFolderEntry(
                        folderId = folderInfo.folderId,
                        parentFolderId = folderInfo.parentDirectoryId,
                        folderName = folderInfo.folderName,
                        createTime = folderInfo.createTime,
                        modifiedTime = folderInfo.modifiedTime,
                        creatorUin = folderInfo.creatorUin,
                        totalFileCount = folderInfo.totalFileCount,
                    )
                }
            }
        }

        return Resp(
            files = files,
            folders = folders,
            isEnd = resp.isEnd,
        )
    }
}
