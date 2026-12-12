package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.model.message.RecordFormat

public class MediaApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    public suspend fun getDownloadUrl(resourceId: String): String =
        TODO("RichMediaDownload")

    public suspend fun getRecordDownloadUrl(
        resourceId: String,
        format: RecordFormat = RecordFormat.ORIGINAL_SILK,
    ): String = TODO("RichMediaDownload (record)")

    public suspend fun getVideoThumbnailUrl(resourceId: String): String =
        TODO("RichMediaDownload (video thumb)")
}
