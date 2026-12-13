package org.ntqqrev.acidify.js.spi

import kotlinx.coroutines.await
import kotlinx.js.JsPlainObject
import org.ntqqrev.acidify.js.generated.JsFaceDetailInput
import org.ntqqrev.acidify.js.generated.toKotlin
import org.ntqqrev.acidify.spi.FaceDetailProvider
import kotlin.js.Promise

@JsExport
@JsPlainObject
@JsName("FaceDetailProvider")
public external interface JsFaceDetailProvider {
    public val getFaceDetail: (faceId: String) -> Promise<JsFaceDetailInput?>
}

internal fun JsFaceDetailProvider.asKotlin(): FaceDetailProvider = FaceDetailProvider { faceId ->
    this@asKotlin.getFaceDetail(faceId).await()?.toKotlin()
}
