package org.ntqqrev.acidify.api

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.json.Json
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.exception.WebApiException
import org.ntqqrev.acidify.internal.json.MarketFacePackageJson
import org.ntqqrev.acidify.internal.service.system.*
import org.ntqqrev.acidify.internal.util.MediaSourceMetadata
import org.ntqqrev.acidify.model.face.*
import org.ntqqrev.acidify.spi.MediaSource
import org.ntqqrev.acidify.spi.MediaSource.Companion.toMediaSource

/**
 * System face, favorite custom face, and market face operations.
 */
public class FaceApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    private val marketFacePackageJson = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    /**
     * Fetches the full flattened system face (QQ emoji / super face) metadata list.
     */
    public suspend fun fetchSystemFaces(): List<FaceDetail> =
        fetchSystemFaceCatalog().allFaces()

    /**
     * Fetches the structured system face catalog (`OidbSvcTrpcTcp.0x9154_1`), preserving panels,
     * panel resource pack URLs, group metadata (including time-limited / holiday groups),
     * extension buttons, and per-face metadata.
     */
    public suspend fun fetchSystemFaceCatalog(
        pullMoment: SystemFacePullMoment = SystemFacePullMoment.REINSTALL,
        pullType: Int = 7,
        expKey: String? = null,
    ): SystemFaceCatalog = client.callService(
        FetchFaceDetails,
        FetchFaceDetails.Req(
            pullMoment = pullMoment.value,
            pullType = pullType,
            expKey = expKey,
        ),
    )

    /**
     * Fetches metadata for a single system face by [faceId], or `null` if not found.
     */
    public suspend fun fetchSystemFace(faceId: String): FaceDetail? =
        fetchSystemFaceDetail(faceId).face

    /**
     * Fetches a single system face by [faceId] (`OidbSvcTrpcTcp.0x9155_1`, `EMOJI_ID_TYPE`),
     * returning both the face metadata and the server's `needRefreshPanel` hint.
     */
    public suspend fun fetchSystemFaceDetail(faceId: String): SystemFaceDetailResult =
        client.callService(FetchFaceDetail, FetchFaceDetail.Req.byEmojiId(faceId))

    /**
     * Fetches a single system face by Qzone [qzoneCode] (`OidbSvcTrpcTcp.0x9155_1`, `QZONE_CODE_ID_TYPE`).
     */
    public suspend fun fetchSystemFaceByQzoneCode(qzoneCode: String): SystemFaceDetailResult =
        client.callService(FetchFaceDetail, FetchFaceDetail.Req.byQzoneCode(qzoneCode))

    /**
     * Fetches a single interactive system face by [packId] and [stickerId]
     * (`OidbSvcTrpcTcp.0x9155_1`, `INTERACT_ID_TYPE`).
     */
    public suspend fun fetchSystemFaceByInteractId(
        packId: Int,
        stickerId: Int,
    ): SystemFaceDetailResult = client.callService(
        FetchFaceDetail,
        FetchFaceDetail.Req.byInteractId(packId, stickerId),
    )

    /**
     * Fetches the account's favorited custom faces (including favorited market faces).
     *
     * When [includeDesc] is `true`, also queries `OidbSvcTrpcTcp.0x902e_1` to populate [CustomFace.desc].
     */
    public suspend fun fetchCustomFaces(includeDesc: Boolean = false): List<CustomFace> {
        val faces = client.callService(FetchCustomFace)
        if (!includeDesc || faces.isEmpty()) return faces
        val descMap = fetchCustomFaceDescs(faces.map { it.resId })
        return faces.map { it.copy(desc = descMap[it.resId].orEmpty()) }
    }

    /**
     * Fetches remarks/descriptions for the specified favorited custom face [resIds].
     *
     * Returns a map from `resId` to its effective description (preferring the user-modified
     * remark over the server default/OCR remark).
     */
    public suspend fun fetchCustomFaceDescs(resIds: List<String>): Map<String, String> {
        if (resIds.isEmpty()) return emptyMap()
        return client.callService(FetchCustomFaceDescs, resIds)
    }

    /**
     * Modifies the remark/description of a single favorited custom face.
     *
     * When [md5] is left blank, it is automatically extracted from the 7-segment [resId].
     */
    public suspend fun modifyCustomFaceDesc(
        resId: String,
        desc: String,
        md5: String = "",
    ) {
        modifyCustomFaceDescs(
            listOf(
                CustomFaceDescUpdate(
                    resId = resId,
                    desc = desc,
                    md5 = md5,
                ),
            ),
        )
    }

    /**
     * Batch modifies remarks/descriptions of favorited custom faces.
     */
    public suspend fun modifyCustomFaceDescs(updates: List<CustomFaceDescUpdate>) {
        if (updates.isEmpty()) return
        client.callService(ModifyCustomFaceDesc, updates)
    }

    /**
     * Deletes a single favorited custom face by its [resId].
     */
    public suspend fun deleteCustomFace(resId: String) {
        deleteCustomFaces(listOf(resId))
    }

    /**
     * Batch deletes favorited custom faces by their [resIds].
     */
    public suspend fun deleteCustomFaces(resIds: List<String>) {
        if (resIds.isEmpty()) return
        client.callService(DeleteCustomFace, resIds)
    }

    /**
     * Adds an arbitrary image from [source] to the account's favorited custom faces.
     *
     * Performs the NTQQ `ImgStore.BDHExpressionRoam` upload ticket request followed by a
     * Highway BDH upload (`commandId = 9`) unless the server reports the face already exists.
     */
    public suspend fun addCustomFace(
        source: MediaSource,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): AddCustomFaceResult {
        val metadata = MediaSourceMetadata.from(source)
        require(metadata.size > 0L) { "Custom face image data must not be empty" }

        val applyResp = client.callService(
            ApplyFavEmojiUpload,
            ApplyFavEmojiUpload.Req(
                fileMd5 = metadata.md5,
                fileSize = metadata.size,
            ),
        )
        if (!applyResp.fileExists) {
            client.highway.uploadCustomFace(
                imageSource = source,
                imageSize = metadata.size,
                imageMd5 = metadata.md5,
                upUkey = applyResp.upUkey,
                svrResId = applyResp.svrResId,
                onProgress = onProgress,
            )
        }
        return AddCustomFaceResult(
            resId = applyResp.svrResId,
            alreadyExists = applyResp.fileExists,
        )
    }

    /**
     * Adds an arbitrary image from raw [data] to the account's favorited custom faces.
     */
    public suspend fun addCustomFace(
        data: ByteArray,
        onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): AddCustomFaceResult = addCustomFace(
        source = data.toMediaSource(),
        onProgress = onProgress,
    )

    /**
     * Fetches installed market face packages, optionally filtered by [tabType].
     */
    public suspend fun fetchMarketFacePackages(
        tabType: MarketFaceTabType? = null,
    ): List<MarketFacePackage> {
        val result = mutableListOf<MarketFacePackage>()
        var segmentFlag = 0
        var sameSegmentTimes = 0
        while (sameSegmentTimes < 4 && segmentFlag != -1) {
            val resp = client.callService(
                FetchMarketFacePackages,
                FetchMarketFacePackages.Req(segmentFlag = segmentFlag),
            )
            result += resp.packages
            if (resp.segmentFlag == segmentFlag) {
                sameSegmentTimes += 1
            } else {
                sameSegmentTimes = 0
            }
            segmentFlag = resp.segmentFlag
        }
        val deduplicated = result.distinctBy { it.emojiPackageId }
        return if (tabType == null) {
            deduplicated
        } else {
            deduplicated.filter { it.tabType == tabType }
        }
    }

    /**
     * Fetches encryption/send keys for the specified market face [hashes] in [packageId].
     */
    public suspend fun fetchMarketFaceKeys(
        packageId: Int,
        hashes: List<String>,
    ): List<String> {
        if (hashes.isEmpty()) return emptyList()
        return client.callService(
            FetchMarketFaceKeys,
            FetchMarketFaceKeys.Req(
                emojiPackageId = packageId,
                emojiIds = hashes,
            ),
        )
    }

    /**
     * Fetches all sticker entries in market face package [packageId].
     */
    public suspend fun fetchMarketFaces(
        packageId: Int,
        fetchKeys: Boolean = true,
    ): List<MarketFace> {
        val shard = ((packageId % 10) + 10) % 10
        val url = "https://i.gtimg.cn/club/item/parcel/$shard/${packageId}_android.json"
        val response = client.httpClient.get(url)
        if (!response.status.isSuccess()) {
            throw WebApiException("Failed to fetch market face package $packageId details", response.status.value)
        }
        val packageJson = marketFacePackageJson.decodeFromString<MarketFacePackageJson>(response.bodyAsText())
        val validImgs = packageJson.imgs.filter { it.id.isNotEmpty() }
        val keyMap = if (fetchKeys && validImgs.isNotEmpty()) {
            val emojiIds = validImgs.map { it.id }
            val keys = fetchMarketFaceKeys(packageId, emojiIds)
            emojiIds.zip(keys).toMap()
        } else {
            emptyMap()
        }
        val packageIsApng = packageJson.isApng != 0
        return validImgs.map { img ->
            MarketFace(
                emojiPackageId = packageId,
                emojiId = img.id,
                name = img.name,
                key = keyMap[img.id].orEmpty(),
                width = img.widthInPhone,
                height = img.heightInPhone,
                isApng = packageIsApng,
                url = "https://gxh.vip.qq.com/club/item/parcel/item/${img.id.take(2)}/${img.id}/raw300.gif",
            )
        }
    }
}
