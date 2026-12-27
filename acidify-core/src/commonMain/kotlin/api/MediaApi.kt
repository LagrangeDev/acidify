package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.proto.message.media.FileId
import org.ntqqrev.acidify.internal.proto.message.media.IndexNode
import org.ntqqrev.acidify.internal.service.message.GroupPicDown
import org.ntqqrev.acidify.internal.service.message.OffPicDown
import org.ntqqrev.acidify.internal.service.message.RichMediaDownload
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.model.message.RecordFormat
import kotlin.io.encoding.Base64

public class MediaApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    private fun decodeFileId(resourceId: String): FileId {
        val remainder = resourceId.length % 4
        val actualLength = if (remainder == 0) {
            resourceId.length
        } else {
            resourceId.length + (4 - remainder)
        }
        val normalizedBase64 = resourceId
            .replace('-', '+')
            .replace('_', '/')
            .padEnd(actualLength, '=')
        return Base64.decode(normalizedBase64).pbDecode()
    }

    public suspend fun getDownloadUrl(resourceId: String): String {
        if (resourceId.startsWith("http://") || resourceId.startsWith("https://")) {
            return resourceId
        }

        OffPicDown.decodeResourceId(resourceId)?.let { req ->
            return client.callService(OffPicDown, req)
        }

        GroupPicDown.decodeResourceId(resourceId)?.let { req ->
            return client.callService(GroupPicDown, req)
        }

        val fileIdDecoded = decodeFileId(resourceId)
        val appId = fileIdDecoded.appId
        val indexNode = IndexNode(
            fileUuid = resourceId,
            storeId = fileIdDecoded.storeId,
            ttl = fileIdDecoded.ttl,
            subType = when (appId) {
                1414, 1416 -> 100
                else -> 0
            },
        )
        return client.callService(
            when (appId) {
                1402 -> RichMediaDownload.PrivateRecord
                1403 -> RichMediaDownload.GroupRecord
                1406 -> RichMediaDownload.PrivateImage
                1407 -> RichMediaDownload.GroupImage
                1413, 1414 -> RichMediaDownload.PrivateVideo
                1415, 1416 -> RichMediaDownload.GroupVideo
                else -> throw IllegalArgumentException("Unsupported resource appId: $appId")
            },
            indexNode,
        )
    }

    public suspend fun getRecordDownloadUrl(
        resourceId: String,
        format: RecordFormat = RecordFormat.ORIGINAL_SILK,
    ): String {
        val url = getDownloadUrl(resourceId)
        return when (format) {
            RecordFormat.ORIGINAL_SILK -> url
                .replace("&format=amr", "")
                .replace("format=amr&", "")
                .removeSuffix("?format=amr")

            RecordFormat.TRANSCODED_AMR -> url
        }
    }

    public suspend fun getVideoThumbnailUrl(resourceId: String): String {
        if (resourceId.startsWith("http://") || resourceId.startsWith("https://")) {
            return resourceId
        }

        val fileIdDecoded = decodeFileId(resourceId)
        val appId = fileIdDecoded.appId
        val indexNode = IndexNode(
            fileUuid = resourceId,
            storeId = fileIdDecoded.storeId,
            ttl = fileIdDecoded.ttl,
            subType = 100,
        )
        return client.callService(
            when (appId) {
                1413, 1414 -> RichMediaDownload.PrivateVideo
                1415, 1416 -> RichMediaDownload.GroupVideo
                else -> throw IllegalArgumentException("Unsupported video resource appId: $appId")
            },
            indexNode,
        )
    }
}
