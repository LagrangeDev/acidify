package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.exception.MessageSendException
import org.ntqqrev.acidify.internal.service.file.*
import org.ntqqrev.acidify.internal.service.friend.FetchFriends
import org.ntqqrev.acidify.internal.util.MediaSourceMetadata
import org.ntqqrev.acidify.model.Peer
import org.ntqqrev.acidify.model.dataline.DatalineFileDownloadInfo
import org.ntqqrev.acidify.model.file.GroupFileSystemList
import org.ntqqrev.acidify.spi.MediaSource
import org.ntqqrev.acidify.spi.MediaSource.Companion.toMediaSource

/**
 * Private file transfer and group filesystem operations.
 */
public class FileApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    /**
     * Uploads a file to a friend and broadcasts the private file notification.
     *
     * @return Uploaded file ID (UUID).
     */
    public suspend fun uploadPrivateFile(
        friendUin: Long,
        fileName: String,
        source: MediaSource,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): String = uploadPrivateFile(
        peer = Peer.Friend(friendUin),
        fileName = fileName,
        source = source,
        onProgress = onProgress,
    )

    /**
     * Uploads a file to a friend [peer] and broadcasts the private file notification.
     *
     * @return Uploaded file ID (UUID).
     */
    public suspend fun uploadPrivateFile(
        peer: Peer.Friend,
        fileName: String,
        source: MediaSource,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): String {
        val friendUid = resolveFriendUid(peer.uin, peer.uid)
        val metadata = MediaSourceMetadata.from(source)
        val md510M = metadata.md510M

        val uploadResp = client.callService(
            UploadPrivateFile,
            UploadPrivateFile.Req(
                senderUid = client.uid,
                receiverUid = friendUid,
                fileName = fileName,
                fileSize = metadata.size,
                fileMd5 = metadata.md5,
                fileSha1 = metadata.sha1,
                md510M = md510M,
                fileTriSha1 = metadata.triSha1,
            ),
        )

        if (!uploadResp.fileExist) {
            client.highway.uploadPrivateFile(
                receiverUin = peer.uin,
                fileName = fileName,
                fileSource = source,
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

        val broadcastResp = client.callService(
            BroadcastPrivateFile,
            BroadcastPrivateFile.Req(
                friendUin = peer.uin,
                friendUid = friendUid,
                fileId = uploadResp.fileId,
                fileMd510M = md510M,
                fileName = fileName,
                fileSize = metadata.size,
                crcMedia = uploadResp.fileCrcMedia,
            ),
        )
        if (broadcastResp.result != 0) {
            throw MessageSendException(broadcastResp.result, broadcastResp.errMsg)
        }

        return uploadResp.fileId
    }

    /**
     * Uploads raw byte data as a private file to a friend.
     *
     * @return Uploaded file ID (UUID).
     */
    public suspend fun uploadPrivateFile(
        friendUin: Long,
        fileName: String,
        data: ByteArray,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): String = uploadPrivateFile(
        friendUin = friendUin,
        fileName = fileName,
        source = data.toMediaSource(),
        onProgress = onProgress,
    )

    /**
     * Uploads raw byte data as a private file to a friend [peer].
     *
     * @return Uploaded file ID (UUID).
     */
    public suspend fun uploadPrivateFile(
        peer: Peer.Friend,
        fileName: String,
        data: ByteArray,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): String = uploadPrivateFile(
        peer = peer,
        fileName = fileName,
        source = data.toMediaSource(),
        onProgress = onProgress,
    )

    /**
     * Uploads a file to a group folder and broadcasts it to the group.
     *
     * @return Uploaded file ID.
     */
    public suspend fun uploadGroupFile(
        groupUin: Long,
        fileName: String,
        source: MediaSource,
        parentFolderId: String = "/",
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): String {
        val metadata = MediaSourceMetadata.from(source)
        val uploadResp = client.callService(
            UploadGroupFile,
            UploadGroupFile.Req(
                groupUin = groupUin,
                fileName = fileName,
                fileSize = metadata.size,
                fileMd5 = metadata.md5,
                fileSha1 = metadata.sha1,
                fileTriSha1 = metadata.triSha1,
                parentFolderId = parentFolderId,
            ),
        )

        if (!uploadResp.fileExist) {
            client.highway.uploadGroupFile(
                senderUin = client.uin,
                groupUin = groupUin,
                fileName = fileName,
                fileSource = source,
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
            BroadcastGroupFile,
            BroadcastGroupFile.Req(
                groupUin = groupUin,
                fileId = uploadResp.fileId,
            ),
        )

        return uploadResp.fileId
    }

    /**
     * Uploads raw byte data to a group folder and broadcasts it to the group.
     *
     * @return Uploaded file ID.
     */
    public suspend fun uploadGroupFile(
        groupUin: Long,
        fileName: String,
        data: ByteArray,
        parentFolderId: String = "/",
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): String = uploadGroupFile(
        groupUin = groupUin,
        fileName = fileName,
        source = data.toMediaSource(),
        parentFolderId = parentFolderId,
        onProgress = onProgress,
    )

    /**
     * Resolves a direct download URL for a private file.
     *
     * @param friendUin Friend UIN associated with the conversation.
     * @param fileId File ID (UUID).
     * @param fileHash File TriSHA1 hash.
     */
    public suspend fun getPrivateFileDownloadUrl(
        @Suppress("UNUSED_PARAMETER") friendUin: Long,
        fileId: String,
        fileHash: String,
    ): String = client.callService(
        GetPrivateFileDownloadUrl,
        GetPrivateFileDownloadUrl.Req(
            fileUuid = fileId,
            fileHash = fileHash,
        ),
    )

    /**
     * Resolves a direct download URL for a private file in [peer].
     *
     * @param peer Friend peer associated with the conversation.
     * @param fileId File ID (UUID).
     * @param fileHash File TriSHA1 hash.
     */
    public suspend fun getPrivateFileDownloadUrl(
        peer: Peer.Friend,
        fileId: String,
        fileHash: String,
    ): String = getPrivateFileDownloadUrl(
        friendUin = peer.uin,
        fileId = fileId,
        fileHash = fileHash,
    )

    /**
     * Resolves a direct download URL for a group file.
     */
    public suspend fun getGroupFileDownloadUrl(
        groupUin: Long,
        fileId: String,
    ): String = client.callService(
        GetGroupFileDownloadUrl,
        GetGroupFileDownloadUrl.Req(
            groupUin = groupUin,
            fileId = fileId,
        ),
    )

    /**
     * Resolves full download endpoint metadata for a Dataline FTN file (`0x211_0x7`, `sub_cmd = 1` / `9`)
     * via `OfflineFilleHandleSvr.pb_ftn_CMD_REQ_APPLY_DOWNLOAD-1200` (`cmd_0x346`, `businessId = 38`,
     * `clientType = 104`).
     *
     * When [DatalineFileDownloadInfo.cookie] is non-empty and the download server rejects unauthenticated
     * requests, pass `Cookie: FTN5K=${info.cookie}` on the HTTP GET request.
     *
     * @param fileId FTN file UUID (`DatalineFtnFile.fileId`).
     * @param ownerType FTN owner type (`2` by default; `1` for sender-owned fallback).
     */
    public suspend fun getDatalineFileDownloadInfo(
        fileId: String,
        ownerType: Int = 2,
    ): DatalineFileDownloadInfo = client.callService(
        GetDatalineFileDownloadUrl,
        GetDatalineFileDownloadUrl.Req(
            fileUuid = fileId,
            ownerType = ownerType,
        ),
    )

    /**
     * Resolves a direct download URL for a Dataline FTN file (`0x211_0x7`, `sub_cmd = 1` / `9`).
     *
     * @param fileId FTN file UUID (`DatalineFtnFile.fileId`).
     * @param ownerType FTN owner type (`2` by default; `1` for sender-owned fallback).
     */
    public suspend fun getDatalineFileDownloadUrl(
        fileId: String,
        ownerType: Int = 2,
    ): String = getDatalineFileDownloadInfo(
        fileId = fileId,
        ownerType = ownerType,
    ).url

    /**
     * Lists files and folders in a group directory.
     */
    public suspend fun listGroupFiles(
        groupUin: Long,
        parentFolderId: String = "/",
        startIndex: Int = 0,
        limit: Int = 100,
    ): GroupFileSystemList {
        require(startIndex >= 0) { "startIndex must be non-negative: $startIndex" }
        require(limit > 0) { "limit must be positive: $limit" }
        val resp = client.callService(
            GetGroupFileList,
            GetGroupFileList.Req(
                groupUin = groupUin,
                targetDirectory = parentFolderId,
                startIndex = startIndex,
                batchSize = limit,
            ),
        )
        return GroupFileSystemList(
            files = resp.files,
            folders = resp.folders,
            isEnd = resp.isEnd,
        )
    }

    /**
     * Moves a group file from [parentFolderId] to [targetFolderId].
     */
    public suspend fun moveGroupFile(
        groupUin: Long,
        fileId: String,
        parentFolderId: String,
        targetFolderId: String,
    ): Unit = client.callService(
        MoveGroupFile,
        MoveGroupFile.Req(
            groupUin = groupUin,
            fileId = fileId,
            parentFolderId = parentFolderId,
            targetFolderId = targetFolderId,
        ),
    )

    /**
     * Renames a group file.
     */
    public suspend fun renameGroupFile(
        groupUin: Long,
        fileId: String,
        parentFolderId: String,
        newFileName: String,
    ): Unit = client.callService(
        RenameGroupFile,
        RenameGroupFile.Req(
            groupUin = groupUin,
            fileId = fileId,
            parentFolderId = parentFolderId,
            newFileName = newFileName,
        ),
    )

    /**
     * Deletes a group file.
     */
    public suspend fun deleteGroupFile(
        groupUin: Long,
        fileId: String,
    ): Unit = client.callService(
        DeleteGroupFile,
        DeleteGroupFile.Req(
            groupUin = groupUin,
            fileId = fileId,
        ),
    )

    /**
     * Converts a temporary group file to a permanent group file.
     */
    public suspend fun persistGroupFile(
        groupUin: Long,
        fileId: String,
    ): Unit = client.callService(
        PersistGroupFile,
        PersistGroupFile.Req(
            groupUin = groupUin,
            fileId = fileId,
        ),
    )

    /**
     * Creates a new root-level folder in a group filesystem.
     *
     * @return Created folder ID.
     */
    public suspend fun createGroupFolder(
        groupUin: Long,
        folderName: String,
    ): String = client.callService(
        CreateGroupFolder,
        CreateGroupFolder.Req(
            groupUin = groupUin,
            folderName = folderName,
        ),
    ).folderId

    /**
     * Renames a group folder.
     */
    public suspend fun renameGroupFolder(
        groupUin: Long,
        folderId: String,
        newFolderName: String,
    ): Unit = client.callService(
        RenameGroupFolder,
        RenameGroupFolder.Req(
            groupUin = groupUin,
            folderId = folderId,
            newFolderName = newFolderName,
        ),
    )

    /**
     * Deletes a group folder.
     */
    public suspend fun deleteGroupFolder(
        groupUin: Long,
        folderId: String,
    ): Unit = client.callService(
        DeleteGroupFolder,
        DeleteGroupFolder.Req(
            groupUin = groupUin,
            folderId = folderId,
        ),
    )

    private suspend fun resolveFriendUid(friendUin: Long, knownUid: String? = null): String {
        if (!knownUid.isNullOrEmpty()) {
            if (friendUin > 0L) {
                client.config.identityResolver.record(friendUin, knownUid)
            }
            return knownUid
        }
        if (client.session.uin == friendUin && client.session.uid.isNotEmpty()) {
            return client.session.uid
        }
        client.config.identityResolver.resolveUid(friendUin)?.let { return it }

        var nextUin: Long? = null
        do {
            val resp = client.callService(FetchFriends, FetchFriends.Req(nextUin))
            nextUin = resp.nextUin
            client.config.identityResolver.recordAll(resp.friendDataList.map { it.uin to it.uid })
            val matched = resp.friendDataList.firstOrNull { it.uin == friendUin }?.uid
            if (!matched.isNullOrEmpty()) {
                return matched
            }
        } while (nextUin != null)

        return client.config.identityResolver.resolveUid(friendUin)
            ?: throw NoSuchElementException("Unable to resolve uid for friend uin $friendUin")
    }
}
