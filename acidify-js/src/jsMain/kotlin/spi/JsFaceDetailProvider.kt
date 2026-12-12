package org.ntqqrev.acidify.js.spi

import kotlinx.coroutines.await
import org.ntqqrev.acidify.js.model.JsFaceDetail
import org.ntqqrev.acidify.js.model.toKotlin
import org.ntqqrev.acidify.spi.FaceDetailProvider
import kotlin.js.Promise

@JsExport
@JsName("FaceDetailProvider")
public external interface JsFaceDetailProvider {
    public fun getFaceDetail(faceId: String): Promise<JsFaceDetail?>
}

internal fun JsFaceDetailProvider.asKotlin(): FaceDetailProvider = FaceDetailProvider { faceId ->
    this@asKotlin.getFaceDetail(faceId).await()?.toKotlin()
}
