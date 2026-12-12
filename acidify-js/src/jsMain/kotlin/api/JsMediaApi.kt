package org.ntqqrev.acidify.js.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.js.model.toRecordFormat
import kotlin.js.Promise

@JsExport
@JsName("MediaApi")
public class JsMediaApi internal constructor(
    private val client: AcidifyClient<*>,
    private val scope: CoroutineScope,
) {
    public fun getDownloadUrl(resourceId: String): Promise<String> = scope.promise {
        client.media.getDownloadUrl(resourceId)
    }

    public fun getRecordDownloadUrl(
        resourceId: String,
        format: String = "original_silk",
    ): Promise<String> = scope.promise {
        client.media.getRecordDownloadUrl(resourceId, format.toRecordFormat())
    }

    public fun getVideoThumbnailUrl(resourceId: String): Promise<String> = scope.promise {
        client.media.getVideoThumbnailUrl(resourceId)
    }
}
