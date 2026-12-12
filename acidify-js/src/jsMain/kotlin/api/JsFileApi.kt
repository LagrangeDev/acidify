package org.ntqqrev.acidify.js.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.js.model.JsGroupFileSystemList
import org.ntqqrev.acidify.js.model.JsPeerInput
import org.ntqqrev.acidify.js.model.toFriendPeer
import org.ntqqrev.acidify.js.model.toJs
import org.ntqqrev.acidify.js.spi.JsMediaSource
import org.ntqqrev.acidify.js.spi.asKotlin
import kotlin.js.Promise

@JsExport
@JsName("FileApi")
public class JsFileApi internal constructor(
    private val client: AcidifyClient<*>,
    private val scope: CoroutineScope,
) {
    public fun uploadPrivateFile(
        friendUin: Long,
        fileName: String,
        source: JsMediaSource,
        onProgress: ((Long, Long) -> Unit)? = null,
    ): Promise<String> = scope.promise {
        client.files.uploadPrivateFile(
            friendUin = friendUin,
            fileName = fileName,
            source = source.asKotlin(),
            onProgress = onProgress,
        )
    }

    public fun uploadPrivateFileByPeer(
        peer: JsPeerInput,
        fileName: String,
        source: JsMediaSource,
        onProgress: ((Long, Long) -> Unit)? = null,
    ): Promise<String> = scope.promise {
        client.files.uploadPrivateFile(
            peer = peer.toFriendPeer(),
            fileName = fileName,
            source = source.asKotlin(),
            onProgress = onProgress,
        )
    }

    public fun uploadGroupFile(
        groupUin: Long,
        fileName: String,
        source: JsMediaSource,
        parentFolderId: String = "/",
        onProgress: ((Long, Long) -> Unit)? = null,
    ): Promise<String> = scope.promise {
        client.files.uploadGroupFile(
            groupUin = groupUin,
            fileName = fileName,
            source = source.asKotlin(),
            parentFolderId = parentFolderId,
            onProgress = onProgress,
        )
    }

    public fun getPrivateFileDownloadUrl(
        friendUin: Long,
        fileId: String,
        fileHash: String,
    ): Promise<String> = scope.promise {
        client.files.getPrivateFileDownloadUrl(friendUin, fileId, fileHash)
    }

    public fun getGroupFileDownloadUrl(groupUin: Long, fileId: String): Promise<String> = scope.promise {
        client.files.getGroupFileDownloadUrl(groupUin, fileId)
    }

    public fun listGroupFiles(
        groupUin: Long,
        parentFolderId: String = "/",
        startIndex: Int = 0,
        limit: Int = 100,
    ): Promise<JsGroupFileSystemList> = scope.promise {
        client.files.listGroupFiles(groupUin, parentFolderId, startIndex, limit).toJs()
    }

    public fun moveGroupFile(
        groupUin: Long,
        fileId: String,
        parentFolderId: String,
        targetFolderId: String,
    ): Promise<Unit> = scope.promise {
        client.files.moveGroupFile(groupUin, fileId, parentFolderId, targetFolderId)
    }

    public fun renameGroupFile(
        groupUin: Long,
        fileId: String,
        parentFolderId: String,
        newFileName: String,
    ): Promise<Unit> = scope.promise {
        client.files.renameGroupFile(groupUin, fileId, parentFolderId, newFileName)
    }

    public fun deleteGroupFile(groupUin: Long, fileId: String): Promise<Unit> = scope.promise {
        client.files.deleteGroupFile(groupUin, fileId)
    }

    public fun persistGroupFile(groupUin: Long, fileId: String): Promise<Unit> = scope.promise {
        client.files.persistGroupFile(groupUin, fileId)
    }

    public fun createGroupFolder(groupUin: Long, folderName: String): Promise<String> = scope.promise {
        client.files.createGroupFolder(groupUin, folderName)
    }

    public fun renameGroupFolder(
        groupUin: Long,
        folderId: String,
        newFolderName: String,
    ): Promise<Unit> = scope.promise {
        client.files.renameGroupFolder(groupUin, folderId, newFolderName)
    }

    public fun deleteGroupFolder(groupUin: Long, folderId: String): Promise<Unit> = scope.promise {
        client.files.deleteGroupFolder(groupUin, folderId)
    }
}
