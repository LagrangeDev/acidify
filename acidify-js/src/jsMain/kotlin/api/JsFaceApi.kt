package org.ntqqrev.acidify.js.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.js.model.JsCustomFace
import org.ntqqrev.acidify.js.model.JsFaceDetail
import org.ntqqrev.acidify.js.model.JsMarketFace
import org.ntqqrev.acidify.js.model.JsMarketFacePackage
import org.ntqqrev.acidify.js.model.toJs
import org.ntqqrev.acidify.js.model.toMarketFaceTabType
import kotlin.js.Promise

@JsExport
@JsName("FaceApi")
public class JsFaceApi internal constructor(
    private val client: AcidifyClient<*>,
    private val scope: CoroutineScope,
) {
    public fun fetchSystemFaces(): Promise<Array<JsFaceDetail>> = scope.promise {
        client.faces.fetchSystemFaces().map { it.toJs() }.toTypedArray()
    }

    public fun fetchSystemFace(faceId: String): Promise<JsFaceDetail?> = scope.promise {
        client.faces.fetchSystemFace(faceId)?.toJs()
    }

    public fun fetchCustomFaces(): Promise<Array<JsCustomFace>> = scope.promise {
        client.faces.fetchCustomFaces().map { it.toJs() }.toTypedArray()
    }

    public fun fetchMarketFacePackages(
        tabType: String? = null,
    ): Promise<Array<JsMarketFacePackage>> = scope.promise {
        client.faces.fetchMarketFacePackages(tabType?.toMarketFaceTabType())
            .map { it.toJs() }
            .toTypedArray()
    }

    public fun fetchMarketFaceKeys(
        packageId: Int,
        hashes: Array<String>,
    ): Promise<Array<String>> = scope.promise {
        client.faces.fetchMarketFaceKeys(packageId, hashes.toList()).toTypedArray()
    }

    public fun fetchMarketFaces(
        packageId: Int,
        fetchKeys: Boolean = true,
    ): Promise<Array<JsMarketFace>> = scope.promise {
        client.faces.fetchMarketFaces(packageId, fetchKeys).map { it.toJs() }.toTypedArray()
    }
}
