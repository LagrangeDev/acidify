package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.model.face.FaceDetail

public class FaceApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    public suspend fun fetchSystemFaces(): List<FaceDetail> =
        TODO("FetchFaceDetails")

    public suspend fun fetchSystemFace(faceId: String): FaceDetail? =
        TODO("FetchFaceDetail")
}
