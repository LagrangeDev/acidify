package org.ntqqrev.acidify.api

import io.ktor.http.*
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.exception.ServiceException
import org.ntqqrev.acidify.internal.proto.collection.*
import org.ntqqrev.acidify.model.collection.*
import kotlin.time.Clock

/**
 * QQ Collection ("收藏") operations backed by the Weiyun Collector protocol
 * (`https://collector.weiyun.com/collector.fcg`).
 */
public class CollectionApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    /**
     * Fetches a page of collection items (metadata and summaries).
     *
     * Pass `startTime = null` (or `-1L`) with [CollectionOrderType.DESCENDING] to load from the newest item,
     * then pass [CollectionPage.nextStartTime] to fetch subsequent pages.
     */
    public suspend fun fetchItems(
        startTime: Long? = null,
        count: Int = 50,
        orderType: CollectionOrderType = CollectionOrderType.DESCENDING,
        type: Int = 0,
        category: Int = 0,
        reqSource: Int? = null,
    ): CollectionPage {
        require(count > 0) { "count must be positive" }
        val effectiveStartTime = startTime ?: when (orderType) {
            CollectionOrderType.DESCENDING -> -1L
            CollectionOrderType.ASCENDING -> 0L
        }
        val effectiveReqSource = reqSource ?: when (orderType) {
            CollectionOrderType.DESCENDING -> 1
            CollectionOrderType.ASCENDING -> 0
        }
        val rspBody = client.weiyunCollector.request(
            cmd = WeiyunCollectorCmd.GET_COLLECTION_LIST,
            reqBody = WeiyunReqMsgBody(
                getCollectionList = GetCollectionListReq(
                    type = type,
                    category = category,
                    filter = 0,
                    startTime = effectiveStartTime,
                    orderType = orderType.rawValue,
                    endTime = 0L,
                    count = count,
                    reqSource = effectiveReqSource,
                    status = 0,
                ),
            ),
        )
        val rsp = rspBody.getCollectionList ?: GetCollectionListRsp()
        val items = rsp.items.map { it.toModel() }
        val hasMore = rsp.result == 0 && items.isNotEmpty()
        val nextStartTime = if (!hasMore) {
            null
        } else {
            when (orderType) {
                CollectionOrderType.DESCENDING -> items.minOfOrNull { it.modifyTime }
                CollectionOrderType.ASCENDING -> items.maxOfOrNull { it.modifyTime }
            }?.takeIf { it != effectiveStartTime }
        }
        return CollectionPage(
            items = items,
            totalCount = rsp.totalCount,
            hasMore = hasMore && nextStartTime != null,
            nextStartTime = nextStartTime,
        )
    }

    /**
     * Fetches full contents (long text, audio bytes, or rich-media sections/attachments)
     * for the specified collection item IDs ([cids]).
     */
    public suspend fun fetchContents(cids: List<String>): List<CollectionContent> {
        if (cids.isEmpty()) return emptyList()
        val rspBody = client.weiyunCollector.request(
            cmd = WeiyunCollectorCmd.GET_COLLECTION_CONTENT,
            reqBody = WeiyunReqMsgBody(
                getCollectionContent = GetCollectionContentReq(cidList = cids),
            ),
        )
        return rspBody.getCollectionContent?.contents?.map { it.toModel() } ?: emptyList()
    }

    /**
     * Fetches both metadata/summary and full content in a single request for the specified [cids].
     */
    public suspend fun fetchFullItems(cids: List<String>): List<CollectionFullItem> {
        if (cids.isEmpty()) return emptyList()
        val rspBody = client.weiyunCollector.request(
            cmd = WeiyunCollectorCmd.GET_COLLECTION_FULL_INFO,
            reqBody = WeiyunReqMsgBody(
                getCollectionFullInfo = GetCollectionFullInfoReq(cidList = cids),
            ),
        )
        return rspBody.getCollectionFullInfo?.entries?.map { entry ->
            CollectionFullItem(
                item = entry.info?.toModel(),
                content = entry.content?.toModel(),
            )
        } ?: emptyList()
    }

    /**
     * Fetches the account's custom collection groups.
     */
    public suspend fun fetchCustomGroups(
        modifyGroupIdTime: Int = 0,
        modifyGroupTime: Int = 0,
    ): CollectionCustomGroupList {
        val rspBody = client.weiyunCollector.request(
            cmd = WeiyunCollectorCmd.GET_CUSTOM_GROUP,
            reqBody = WeiyunReqMsgBody(
                getCustomGroup = GetCustomGroupReq(
                    modifyGroupIdTime = modifyGroupIdTime,
                    modifyGroupTime = modifyGroupTime,
                ),
            ),
        )
        val rsp = rspBody.getCustomGroup ?: GetCustomGroupRsp()
        return CollectionCustomGroupList(
            groups = rsp.groups.map {
                CollectionCustomGroup(
                    groupId = it.groupId,
                    name = it.name,
                    createTime = it.createTime.toUInt().toLong(),
                    modifyTime = it.modifyTime.toUInt().toLong(),
                    totalCount = it.totalCount,
                )
            },
            modifyGroupTime = rsp.modifyGroupTime.toUInt().toLong(),
            modifyGroupIdTime = rsp.modifyGroupIdTime.toUInt().toLong(),
        )
    }

    /**
     * Fetches a page of `cid -> customGroupId` mappings.
     */
    public suspend fun fetchItemGroupMappings(
        startTime: Int = 0,
        count: Int = 50,
    ): CollectionGroupMappingPage {
        require(count > 0) { "count must be positive" }
        val rspBody = client.weiyunCollector.request(
            cmd = WeiyunCollectorCmd.GET_COLLECTION_GROUP_LIST,
            reqBody = WeiyunReqMsgBody(
                getCollectionGroupList = GetCollectionGroupListReq(
                    startTime = startTime,
                    flag = 0,
                    count = count,
                ),
            ),
        )
        val rsp = rspBody.getCollectionGroupList ?: GetCollectionGroupListRsp()
        return CollectionGroupMappingPage(
            items = rsp.items.map {
                CollectionGroupMapping(
                    cid = it.cid,
                    groupId = it.groupId,
                    modifyTime = it.modifyTime.toUInt().toLong(),
                )
            },
            nextTime = rsp.nextTime,
            hasMore = rsp.hasMore != 0 && rsp.items.isNotEmpty(),
        )
    }

    /**
     * Fetches the account's collection storage quota (`totalSpace` and `usedSpace` in bytes).
     */
    public suspend fun fetchUserInfo(): CollectionUserInfo {
        val rspBody = client.weiyunCollector.request(
            cmd = WeiyunCollectorCmd.GET_USER_INFO,
            reqBody = WeiyunReqMsgBody(
                getUserInfo = GetCollectorUserInfoReq(flag = 1),
            ),
        )
        val rsp = rspBody.getUserInfo ?: GetCollectorUserInfoRsp()
        return CollectionUserInfo(
            totalSpace = rsp.totalSpace,
            usedSpace = rsp.usedSpace,
        )
    }

    /**
     * Applies for a direct download URL and Cookie header for a file or video stored in a collection item.
     *
     * When [needThumb] is `true` and [thumbSize] > 0, appends `&pictype=scaled&size={thumbSize}*{thumbSize}`.
     */
    public suspend fun applyFileDownload(
        cid: String,
        fileInfo: CollectionFileInfo,
        needThumb: Boolean = false,
        thumbSize: Int = 0,
    ): CollectionFileDownloadInfo {
        require(cid.isNotEmpty()) { "cid must not be empty" }
        val rspBody = client.weiyunCollector.request(
            cmd = WeiyunCollectorCmd.APPLY_DOWNLOAD_FILE,
            reqBody = WeiyunReqMsgBody(
                applyDownloadFile = ApplyDownloadFileReq(
                    cid = cid,
                    fileInfo = CollectionFileInfoReqPb(
                        src = fileInfo.src,
                        uid = fileInfo.uid,
                        bid = fileInfo.bid,
                        fid = fileInfo.fid,
                        name = fileInfo.name,
                        size = fileInfo.size,
                        md5 = fileInfo.md5.hexToBytes(),
                        sha1 = fileInfo.sha1.hexToBytes(),
                        category = fileInfo.category,
                        ntUid = fileInfo.ntUid,
                    ),
                    needThumb = needThumb,
                ),
            ),
        )
        val rsp = rspBody.applyDownloadFile ?: throw ServiceException(
            cmd = "weiyun.collector.${WeiyunCollectorCmd.APPLY_DOWNLOAD_FILE}",
            retCode = -1,
            extra = "Missing ApplyDownloadFile response",
        )
        return buildFileDownloadInfo(
            rsp = rsp,
            fileName = fileInfo.name,
            needThumb = needThumb,
            thumbSize = thumbSize,
        )
    }

    /**
     * Creates a plain-text / note collection item via `cmd 20009`.
     *
     * Local media uploads ([mediaUploads]) are reserved for future Weiyun upload pipeline
     * support and currently throw [UnsupportedOperationException].
     */
    public suspend fun createTextItem(
        text: String,
        title: String = "",
        customGroupId: Int = 0,
        needShareUrl: Boolean = false,
        mediaUploads: List<CollectionMediaAttachment> = emptyList(),
    ): CollectionCreateResult {
        require(text.isNotEmpty() || title.isNotEmpty()) { "text and title cannot both be empty" }
        ensureNoUnsupportedMediaUploads(mediaUploads)
        val escapedHtml = escapeCollectionHtml(text)
        val rawData = "<div class=\"section last\">$escapedHtml</div>"
        val brief = text.ifEmpty { title }
        val commonInfo = buildDefaultCommonInfo(
            category = DEFAULT_CREATE_CATEGORY,
            customGroupId = customGroupId,
        )
        val rspBody = client.weiyunCollector.request(
            cmd = WeiyunCollectorCmd.ADD_RICH_MEDIA_COLLECTION,
            reqBody = WeiyunReqMsgBody(
                addRichMediaCollection = AddRichMediaCollectionReq(
                    commonInfo = commonInfo,
                    richMediaSummary = CollectionRichMediaSummaryReqPb(
                        title = title,
                        subTitle = "",
                        brief = brief,
                        picList = emptyList(),
                        contentType = 1,
                        originalUri = "",
                        publisher = "",
                        richMediaVersion = 1,
                    ),
                    richMediaContent = CollectionRichMediaContentReqPb(
                        rawData = rawData,
                        bizDataList = emptyList(),
                        picList = emptyList(),
                        fileList = emptyList(),
                    ),
                    needShareUrl = needShareUrl,
                ),
            ),
        )
        val rsp = rspBody.addRichMediaCollection ?: AddRichMediaCollectionRsp()
        return CollectionCreateResult(
            cid = rsp.cid,
            modifyTime = rsp.modifyTime,
            shareUrl = rsp.shareUrl,
        )
    }

    /**
     * Reserved entry point for creating an image, file, video, or audio collection item by
     * uploading local media to Weiyun (`cmd 20010` + Weiyun chunked upload + `20006/20007/20009/20028`).
     *
     * Media upload is not implemented yet; this method always throws [UnsupportedOperationException].
     */
    public suspend fun createMediaItem(
        media: CollectionMediaAttachment,
        customGroupId: Int = 0,
    ): CollectionCreateResult {
        ensureNoUnsupportedMediaUploads(listOf(media))
        throw UnsupportedOperationException(MEDIA_UPLOAD_UNSUPPORTED_MESSAGE)
    }

    /**
     * Modifies an existing collection item's metadata, summary, and content (`cmd 20012`).
     *
     * Local media uploads ([CollectionEditDraft.mediaUploads]) are reserved for future
     * Weiyun upload pipeline support and currently throw [UnsupportedOperationException].
     */
    public suspend fun editItem(
        item: CollectionItem,
        content: CollectionContent,
        mediaUploads: List<CollectionMediaAttachment> = emptyList(),
    ): CollectionEditResult {
        require(item.cid.isNotEmpty()) { "cid must not be empty" }
        ensureNoUnsupportedMediaUploads(mediaUploads)
        val rspBody = client.weiyunCollector.request(
            cmd = WeiyunCollectorCmd.MOD_COLLECTION,
            reqBody = WeiyunReqMsgBody(
                modCollection = ModCollectionReq(
                    info = item.toReqPb(),
                    content = content.toReqPb(),
                ),
            ),
        )
        val rsp = rspBody.modCollection ?: ModCollectionRsp()
        return CollectionEditResult(modifyTime = rsp.modifyTime)
    }

    /**
     * Deletes one or more collection items by [cids] (`cmd 20002`).
     */
    public suspend fun deleteItems(cids: List<String>): CollectionDeleteResult {
        if (cids.isEmpty()) return CollectionDeleteResult(emptyList())
        val rspBody = client.weiyunCollector.request(
            cmd = WeiyunCollectorCmd.DEL_COLLECTION,
            reqBody = WeiyunReqMsgBody(
                delCollection = DelCollectionReq(cidList = cids),
            ),
        )
        val rsp = rspBody.delCollection ?: DelCollectionRsp()
        return CollectionDeleteResult(results = rsp.results)
    }

    private fun buildDefaultCommonInfo(
        category: Int,
        customGroupId: Int,
        bizDataList: List<String> = emptyList(),
    ): CollectionCommonInfoReqPb {
        val nowMs = Clock.System.now().toEpochMilliseconds()
        return CollectionCommonInfoReqPb(
            bid = DEFAULT_BID,
            category = category,
            author = CollectionAuthorReqPb(
                type = AUTHOR_TYPE_UIN,
                numId = client.uin,
                strId = "",
                groupId = 0L,
                groupName = "",
                uid = client.uid,
            ),
            createTime = nowMs,
            collectTime = nowMs,
            bizKey = "",
            bizDataList = bizDataList,
            customGroupId = customGroupId,
            flag = 0,
            qzoneUgcKey = "",
        )
    }

    internal companion object {
        internal const val DEFAULT_BID: Int = 1
        internal const val DEFAULT_CREATE_CATEGORY: Int = 2 // kQQCreate
        internal const val AUTHOR_TYPE_UIN: Int = 1 // kUin
        internal const val MEDIA_UPLOAD_UNSUPPORTED_MESSAGE: String =
            "Uploading collection media files is not supported yet"

        internal fun ensureNoUnsupportedMediaUploads(uploads: List<CollectionMediaAttachment>) {
            if (uploads.isNotEmpty()) {
                throw UnsupportedOperationException(MEDIA_UPLOAD_UNSUPPORTED_MESSAGE)
            }
        }

        internal fun escapeCollectionHtml(text: String): String = buildString(text.length) {
            var i = 0
            while (i < text.length) {
                when (val ch = text[i]) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&#39;")
                    '\r' -> {
                        if (i + 1 < text.length && text[i + 1] == '\n') {
                            i++
                        }
                        append("<br/>")
                    }

                    '\n' -> append("<br/>")
                    else -> append(ch)
                }
                i++
            }
        }

        internal fun buildFileDownloadInfo(
            rsp: ApplyDownloadFileRsp,
            fileName: String,
            needThumb: Boolean,
            thumbSize: Int,
        ): CollectionFileDownloadInfo {
            val control = rsp.downloadControl
            if (control != null && control.allowDownload != 1) {
                throw ServiceException(
                    cmd = "weiyun.collector.${WeiyunCollectorCmd.APPLY_DOWNLOAD_FILE}",
                    retCode = control.allowDownload,
                    extra = control.message.ifEmpty { "file is not allowed to download" },
                )
            }

            val isHttps = rsp.httpsDownloadHost.isNotEmpty()
            val host = if (isHttps) rsp.httpsDownloadHost else rsp.downloadIp
            val port = if (isHttps) rsp.httpsDownloadPort else rsp.downloadPort
            val scheme = if (isHttps) "https" else "http"
            val authority = if (port != 0) "$host:$port" else host
            val encryptHex = rsp.downloadEncryptUrl.toLowerHex()
            val encodedName = fileName.encodeURLQueryComponent()
            val thumbSuffix = if (needThumb && thumbSize > 0) {
                "&pictype=scaled&size=$thumbSize*$thumbSize"
            } else {
                ""
            }
            val url = "$scheme://$authority/ftn_handler/$encryptHex/?fname=$encodedName$thumbSuffix"
            val cookie = if (rsp.cookieName.isNotEmpty() && rsp.cookieValue.isNotEmpty()) {
                "${rsp.cookieName}=${rsp.cookieValue}"
            } else {
                ""
            }

            return CollectionFileDownloadInfo(
                url = url,
                cookie = cookie,
                cookieName = rsp.cookieName,
                cookieValue = rsp.cookieValue,
                downloadHost = host,
                downloadPort = port,
                isHttps = isHttps,
            )
        }
    }
}

private fun CollectionInfoPb.toModel(): CollectionItem = CollectionItem(
    cid = cid,
    type = CollectionType.fromRawValue(type),
    rawType = type,
    status = status,
    author = author.toModel(),
    bid = bid,
    category = category,
    createTime = createTime,
    collectTime = collectTime,
    modifyTime = modifyTime,
    sequence = sequence,
    bizKey = bizKey,
    bizDataList = bizDataList,
    summary = summary?.toModel(),
    shareUrl = shareUrl,
    customGroupId = customGroupId,
    securityBeat = securityBeat != 0,
    qzoneUgcKey = qzoneUgcKey,
)

private fun CollectionAuthorPb.toModel(): CollectionAuthor = CollectionAuthor(
    type = type,
    numId = numId,
    strId = strId,
    groupId = groupId,
    groupName = groupName,
    uid = uid,
)

private fun CollectionPicInfoPb.toModel(): CollectionPicInfo = CollectionPicInfo(
    uri = uri,
    md5 = md5.toLowerHex(),
    sha1 = sha1.toLowerHex(),
    name = name,
    note = note,
    width = width,
    height = height,
    size = size,
    type = type,
    owner = owner?.toModel(),
    picId = picId,
)

private fun CollectionFileInfoPb.toModel(): CollectionFileInfo = CollectionFileInfo(
    src = src,
    uid = uid,
    bid = bid,
    fid = fid,
    name = name,
    size = size,
    md5 = md5.toLowerHex(),
    sha1 = sha1.toLowerHex(),
    category = category,
    ntUid = ntUid,
)

private fun CollectionSummaryPb.toModel(): CollectionSummary = CollectionSummary(
    text = textSummary?.let {
        CollectionTextSummary(
            brief = it.brief,
            hasEmoji = it.hasEmoji,
        )
    },
    link = linkSummary?.let {
        CollectionLinkSummary(
            url = it.url,
            title = it.title,
            publisher = it.publisher,
            brief = it.brief,
            picList = it.picList.map { pic -> pic.toModel() },
            type = it.type,
            resourceUrl = it.resourceUrl,
        )
    },
    gallery = gallerySummary?.let {
        CollectionGallerySummary(
            picList = it.picList.map { pic -> pic.toModel() },
            notes = it.notes,
        )
    },
    audio = audioSummary?.let {
        CollectionAudioSummary(
            duration = it.duration,
            stt = it.stt,
            note = it.note,
        )
    },
    video = videoSummary?.let {
        CollectionVideoSummary(
            title = it.title,
            duration = it.duration,
            format = it.format,
            category = it.category,
            previewType = it.previewType,
            previewPicInfo = it.previewPicInfo?.toModel(),
            storeType = it.storeType,
            storeFileInfo = it.storeFileInfo?.toModel(),
        )
    },
    file = fileSummary?.let {
        CollectionFileSummary(
            fileInfo = it.fileInfo?.toModel(),
            srcFileInfo = it.srcFileInfo?.toModel(),
        )
    },
    location = locationSummary?.let {
        CollectionLocationSummary(
            name = it.name,
            latitude = it.latitude,
            longitude = it.longitude,
            altitude = it.altitude,
            address = it.address,
            note = it.note,
        )
    },
    richMedia = richMediaSummary?.let {
        CollectionRichMediaSummary(
            title = it.title,
            subTitle = it.subTitle,
            brief = it.brief,
            picList = it.picList.map { pic -> pic.toModel() },
            contentType = it.contentType,
            originalUri = it.originalUri,
            publisher = it.publisher,
            richMediaVersion = it.richMediaVersion,
        )
    },
)

private fun CollectionContentPb.toModel(): CollectionContent = CollectionContent(
    text = textContent?.let {
        CollectionTextContent(
            data = it.data,
            hasEmoji = it.hasEmoji,
        )
    },
    audio = audioContent?.let {
        CollectionAudioContent(data = it.data)
    },
    richMedia = richMediaContent?.let { content ->
        CollectionRichMediaContent(
            sections = content.richMedia?.sections?.map { section ->
                CollectionRichMediaSection(
                    items = section.items.map { item ->
                        CollectionRichMediaItem(
                            type = item.type,
                            paragraph = item.paragraph?.let { p ->
                                CollectionParagraph(
                                    text = p.text,
                                    style = p.style?.let { s ->
                                        CollectionRichMediaStyle(
                                            style1 = s.style1,
                                            style2 = s.style2,
                                            style3 = s.style3,
                                            style4 = s.style4,
                                        )
                                    },
                                )
                            },
                            anchor = item.anchor?.let { a ->
                                CollectionAnchor(
                                    text = a.text,
                                    url = a.url,
                                )
                            },
                            picInfo = item.picInfo?.toModel(),
                        )
                    },
                )
            } ?: emptyList(),
            rawData = content.rawData,
            bizDataList = content.bizDataList,
            picList = content.picList.map { it.toModel() },
            fileList = content.fileList.map { it.toModel() },
        )
    },
)

internal fun CollectionFileInfo.toReqPb(): CollectionFileInfoReqPb = CollectionFileInfoReqPb(
    src = src,
    uid = uid,
    bid = bid,
    fid = fid,
    name = name,
    size = size,
    md5 = md5.hexToBytes(),
    sha1 = sha1.hexToBytes(),
    category = category,
    ntUid = ntUid,
)

internal fun CollectionAuthor.toReqPb(): CollectionAuthorReqPb = CollectionAuthorReqPb(
    type = type,
    numId = numId,
    strId = strId,
    groupId = groupId,
    groupName = groupName,
    uid = uid,
)

internal fun CollectionPicInfo.toReqPb(): CollectionPicInfoReqPb = CollectionPicInfoReqPb(
    uri = uri,
    md5 = md5.hexToBytes(),
    sha1 = sha1.hexToBytes(),
    name = name,
    note = note,
    width = width,
    height = height,
    size = size,
    type = type,
    owner = owner?.toReqPb(),
    picId = picId,
)

internal fun CollectionSummary.toReqPb(): CollectionSummaryReqPb = CollectionSummaryReqPb(
    textSummary = text?.let {
        CollectionTextSummaryReqPb(brief = it.brief, hasEmoji = it.hasEmoji)
    },
    linkSummary = link?.let {
        CollectionLinkSummaryReqPb(
            url = it.url,
            title = it.title,
            publisher = it.publisher,
            brief = it.brief,
            picList = it.picList.map { pic -> pic.toReqPb() },
            type = it.type,
            resourceUrl = it.resourceUrl,
        )
    },
    gallerySummary = gallery?.let {
        CollectionGallerySummaryReqPb(
            picList = it.picList.map { pic -> pic.toReqPb() },
            notes = it.notes,
        )
    },
    audioSummary = audio?.let {
        CollectionAudioSummaryReqPb(
            duration = it.duration,
            stt = it.stt,
            note = it.note,
        )
    },
    videoSummary = video?.let {
        CollectionVideoSummaryReqPb(
            title = it.title,
            duration = it.duration,
            format = it.format,
            category = it.category,
            previewType = it.previewType,
            previewPicInfo = it.previewPicInfo?.toReqPb(),
            storeType = it.storeType,
            storeFileInfo = it.storeFileInfo?.toReqPb(),
        )
    },
    fileSummary = file?.let {
        CollectionFileSummaryReqPb(
            fileInfo = it.fileInfo?.toReqPb(),
            srcFileInfo = it.srcFileInfo?.toReqPb(),
        )
    },
    locationSummary = location?.let {
        CollectionLocationSummaryReqPb(
            name = it.name,
            latitude = it.latitude,
            longitude = it.longitude,
            altitude = it.altitude,
            address = it.address,
            note = it.note,
        )
    },
    richMediaSummary = richMedia?.let {
        CollectionRichMediaSummaryReqPb(
            title = it.title,
            subTitle = it.subTitle,
            brief = it.brief,
            picList = it.picList.map { pic -> pic.toReqPb() },
            contentType = it.contentType,
            originalUri = it.originalUri,
            publisher = it.publisher,
            richMediaVersion = it.richMediaVersion,
        )
    },
)

internal fun CollectionItem.toReqPb(): CollectionInfoReqPb = CollectionInfoReqPb(
    cid = cid,
    type = if (rawType != 0) rawType else type.rawValue,
    status = status,
    author = author.toReqPb(),
    bid = bid,
    subBid = 0,
    ext = "",
    category = category,
    createTime = createTime,
    collectTime = collectTime,
    modifyTime = modifyTime,
    sequence = sequence,
    bizKey = bizKey,
    bizDataList = bizDataList,
    summary = summary?.toReqPb(),
    isFavorite = false,
    extTime = 0L,
    shareUrl = shareUrl,
    shareStatus = 0,
    customGroupId = customGroupId,
    securityBeat = if (securityBeat) 1 else 0,
    qzoneUgcKey = qzoneUgcKey,
)

internal fun CollectionContent.toReqPb(): CollectionContentReqPb = CollectionContentReqPb(
    textContent = text?.let {
        CollectionTextContentReqPb(data = it.data, hasEmoji = it.hasEmoji)
    },
    audioContent = audio?.let {
        CollectionAudioContentReqPb(data = it.data)
    },
    locationContent = null,
    richMediaContent = richMedia?.let {
        CollectionRichMediaContentReqPb(
            rawData = it.rawData,
            bizDataList = it.bizDataList,
            picList = it.picList.map { pic -> pic.toReqPb() },
            fileList = it.fileList.map { file -> file.toReqPb() },
        )
    },
)

private val HEX_CHARS = charArrayOf(
    '0', '1', '2', '3', '4', '5', '6', '7',
    '8', '9', 'a', 'b', 'c', 'd', 'e', 'f',
)

internal fun ByteArray.toLowerHex(): String {
    if (isEmpty()) return ""
    val chars = CharArray(size * 2)
    for (i in indices) {
        val v = this[i].toInt() and 0xff
        chars[i * 2] = HEX_CHARS[v ushr 4]
        chars[i * 2 + 1] = HEX_CHARS[v and 0x0f]
    }
    return chars.concatToString()
}

internal fun String.hexToBytes(): ByteArray {
    if (isEmpty()) return byteArrayOf()
    require(length % 2 == 0) { "Hex string must have even length: $length" }
    return ByteArray(length / 2) { i ->
        val hi = digitOf(this[i * 2])
        val lo = digitOf(this[i * 2 + 1])
        ((hi shl 4) or lo).toByte()
    }
}

private fun digitOf(c: Char): Int = when (c) {
    in '0'..'9' -> c - '0'
    in 'a'..'f' -> c - 'a' + 10
    in 'A'..'F' -> c - 'A' + 10
    else -> throw IllegalArgumentException("Invalid hex character: $c")
}
