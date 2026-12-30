package org.ntqqrev.acidify.api

import io.ktor.http.*
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.exception.ServiceException
import org.ntqqrev.acidify.internal.collection.CollectionMediaUploader
import org.ntqqrev.acidify.internal.proto.collection.*
import org.ntqqrev.acidify.internal.util.MediaSourceMetadata
import org.ntqqrev.acidify.model.collection.*
import org.ntqqrev.acidify.spi.MediaSource
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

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
        syncPolicy: Int? = null,
    ): CollectionPage {
        require(count > 0) { "count must be positive" }
        val effectiveStartTime = startTime ?: when (orderType) {
            CollectionOrderType.DESCENDING -> -1L
            CollectionOrderType.ASCENDING -> 0L
        }
        val effectiveSyncPolicy = syncPolicy ?: when (orderType) {
            CollectionOrderType.DESCENDING -> 1
            CollectionOrderType.ASCENDING -> 0
        }
        val rspBody = client.weiyunCollector.request(
            cmd = WeiyunCollectorCmd.GET_COLLECTION_LIST,
            reqBody = WeiyunReqMsgBody(
                getCollectionList = GetCollectionListReq(
                    type = type,
                    bid = 0,
                    category = category,
                    startTime = effectiveStartTime,
                    orderType = orderType.rawValue,
                    startPos = 0L,
                    count = count,
                    syncPolicy = effectiveSyncPolicy,
                    reqSource = 0,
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
                    modifyGroupIdTime = modifyGroupIdTime.toLong(),
                    modifyGroupTime = modifyGroupTime.toLong(),
                ),
            ),
        )
        val rsp = rspBody.getCustomGroup ?: GetCustomGroupRsp()
        return CollectionCustomGroupList(
            groups = rsp.groups.map {
                CollectionCustomGroupList.Group(
                    groupId = it.groupId,
                    name = it.name,
                    createTime = it.createTime,
                    modifyTime = it.modifyTime,
                    totalCount = it.totalCount,
                )
            },
            modifyGroupTime = rsp.modifyGroupTime,
            modifyGroupIdTime = rsp.modifyGroupIdTime,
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
                    startTime = startTime.toLong(),
                    orderType = 0,
                    count = count,
                ),
            ),
        )
        val rsp = rspBody.getCollectionGroupList ?: GetCollectionGroupListRsp()
        val items = rsp.items.map {
            CollectionGroupMappingPage.Mapping(
                cid = it.cid,
                groupId = it.groupId,
                modifyTime = it.modifyTime,
            )
        }
        val hasMore = rsp.result == 0 && items.isNotEmpty()
        val nextStartTime = if (!hasMore) {
            null
        } else {
            items.maxOfOrNull { it.modifyTime }
                ?.takeIf { it != startTime.toLong() }
        }
        return CollectionGroupMappingPage(
            items = items,
            nextTime = nextStartTime?.toInt() ?: 0,
            hasMore = hasMore && nextStartTime != null,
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
     * Creates a text / rich-media collection item via `cmd 20009`, optionally uploading embedded
     * [CollectionMediaAttachment.Image] and [CollectionMediaAttachment.File] attachments.
     */
    public suspend fun createTextItem(
        text: String,
        title: String = "",
        customGroupId: Int = 0,
        needShareUrl: Boolean = false,
        mediaUploads: List<CollectionMediaAttachment> = emptyList(),
    ): CollectionCreateResult {
        require(text.isNotEmpty() || title.isNotEmpty() || mediaUploads.isNotEmpty()) {
            "text, title, and mediaUploads cannot all be empty"
        }
        val uploaded = uploadEmbeddedAttachments(mediaUploads)
        val sections = buildList {
            if (text.isNotEmpty()) {
                add(escapeCollectionHtml(text))
            }
            for (fragment in uploaded.htmlFragments) {
                add(fragment)
            }
        }
        val rawData = wrapRichMediaSections(sections)
        val brief = text.ifEmpty {
            title.ifEmpty { uploaded.files.firstOrNull()?.name ?: "" }
        }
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
                        picList = uploaded.pics,
                        contentType = 1,
                        originalUri = "",
                        publisher = "",
                        richMediaVersion = 1,
                    ),
                    richMediaContent = CollectionRichMediaContentReqPb(
                        rawData = rawData,
                        bizDataList = emptyList(),
                        picList = uploaded.pics,
                        fileList = uploaded.files,
                    ),
                    needShareUrl = needShareUrl,
                ),
            ),
        )
        val rsp = rspBody.addRichMediaCollection ?: AddRichMediaCollectionRsp()
        return CollectionCreateResult(
            cid = rsp.cid,
            modifyTime = rsp.collectTime,
            shareUrl = rsp.shareUrl,
        )
    }

    /**
     * Creates a standalone media collection item by uploading local media to Weiyun:
     * - [CollectionMediaAttachment.Image]: `cmd 20010` + `pic.pieceup.qq.com` -> `cmd 20009` (`RICH_MEDIA`)
     * - [CollectionMediaAttachment.File]: `cmd 20010` + `/ftn_handler` -> `cmd 20007` (`FILE`)
     * - [CollectionMediaAttachment.Video]: `cmd 20010` + cover/video upload -> `cmd 20028` (`VIDEO`)
     * - [CollectionMediaAttachment.Audio]: inline audio bytes -> `cmd 20006` (`AUDIO`)
     */
    public suspend fun createMediaItem(
        media: CollectionMediaAttachment,
        customGroupId: Int = 0,
    ): CollectionCreateResult {
        val commonInfo = buildDefaultCommonInfo(
            category = DEFAULT_CREATE_CATEGORY,
            customGroupId = customGroupId,
        )
        return when (media) {
            is CollectionMediaAttachment.Image -> {
                val uploaded = uploadResources(
                    pics = listOf(
                        PendingPicUpload(
                            source = media.source,
                            fileName = media.fileName,
                            note = media.note,
                            width = media.width,
                            height = media.height,
                        ),
                    ),
                    files = emptyList(),
                )
                val pic = uploaded.pics.single()
                val rawData = wrapRichMediaSections(listOf(buildPicImgHtml(pic)))
                val rspBody = client.weiyunCollector.request(
                    cmd = WeiyunCollectorCmd.ADD_RICH_MEDIA_COLLECTION,
                    reqBody = WeiyunReqMsgBody(
                        addRichMediaCollection = AddRichMediaCollectionReq(
                            commonInfo = commonInfo,
                            richMediaSummary = CollectionRichMediaSummaryReqPb(
                                title = "",
                                subTitle = "",
                                brief = media.note,
                                picList = listOf(pic),
                                contentType = 1,
                                originalUri = "",
                                publisher = "",
                                richMediaVersion = 1,
                            ),
                            richMediaContent = CollectionRichMediaContentReqPb(
                                rawData = rawData,
                                bizDataList = emptyList(),
                                picList = listOf(pic),
                                fileList = emptyList(),
                            ),
                            needShareUrl = false,
                        ),
                    ),
                )
                val rsp = rspBody.addRichMediaCollection ?: AddRichMediaCollectionRsp()
                CollectionCreateResult(
                    cid = rsp.cid,
                    modifyTime = rsp.collectTime,
                    shareUrl = rsp.shareUrl,
                )
            }

            is CollectionMediaAttachment.File -> {
                require(media.fileName.isNotEmpty()) { "fileName must not be empty for file collections" }
                val uploaded = uploadResources(
                    pics = emptyList(),
                    files = listOf(
                        PendingFileUpload(
                            source = media.source,
                            fileName = media.fileName,
                        ),
                    ),
                )
                val file = uploaded.files.single()
                val rspBody = client.weiyunCollector.request(
                    cmd = WeiyunCollectorCmd.ADD_FILE_COLLECTION,
                    reqBody = WeiyunReqMsgBody(
                        addFileCollection = AddFileCollectionReq(
                            commonInfo = commonInfo,
                            fileSummary = CollectionFileSummaryReqPb(
                                fileInfo = file,
                                srcFileInfo = null,
                            ),
                        ),
                    ),
                )
                val rsp = rspBody.addFileCollection ?: AddFileCollectionRsp()
                CollectionCreateResult(
                    cid = rsp.cid,
                    modifyTime = rsp.collectTime,
                )
            }

            is CollectionMediaAttachment.Video -> {
                require(media.fileName.isNotEmpty()) { "fileName must not be empty for video collections" }
                val coverPics = media.cover?.let { coverSource ->
                    listOf(
                        PendingPicUpload(
                            source = coverSource,
                            fileName = "${media.fileName}.jpg",
                            note = "",
                            width = media.coverWidth,
                            height = media.coverHeight,
                        ),
                    )
                } ?: emptyList()
                val uploaded = uploadResources(
                    pics = coverPics,
                    files = listOf(
                        PendingFileUpload(
                            source = media.source,
                            fileName = media.fileName,
                        ),
                    ),
                )
                val coverPic = uploaded.pics.firstOrNull()
                val videoFile = uploaded.files.single()
                val rspBody = client.weiyunCollector.request(
                    cmd = WeiyunCollectorCmd.ADD_VIDEO_COLLECTION,
                    reqBody = WeiyunReqMsgBody(
                        addVideoCollection = AddVideoCollectionReq(
                            commonInfo = commonInfo,
                            videoSummary = CollectionVideoSummaryReqPb(
                                title = media.title.ifEmpty { media.fileName },
                                duration = media.duration,
                                format = media.format,
                                category = 0,
                                previewType = if (coverPic != null) VIDEO_PREVIEW_TYPE_PIC else 0,
                                previewPicInfo = coverPic,
                                storeType = VIDEO_STORE_TYPE_WEIYUN,
                                storeFileInfo = videoFile,
                            ),
                        ),
                    ),
                )
                val rsp = rspBody.addVideoCollection ?: AddVideoCollectionRsp()
                CollectionCreateResult(
                    cid = rsp.cid,
                    modifyTime = rsp.collectTime,
                )
            }

            is CollectionMediaAttachment.Audio -> {
                val audioBytes = media.source.readByteArrayAsync()
                val rspBody = client.weiyunCollector.request(
                    cmd = WeiyunCollectorCmd.ADD_AUDIO_COLLECTION,
                    reqBody = WeiyunReqMsgBody(
                        addAudioCollection = AddAudioCollectionReq(
                            commonInfo = commonInfo,
                            audioSummary = CollectionAudioSummaryReqPb(
                                duration = media.duration,
                                stt = media.stt,
                                note = media.note,
                            ),
                            audioContent = CollectionAudioContentReqPb(
                                data = audioBytes,
                            ),
                        ),
                    ),
                )
                val rsp = rspBody.addAudioCollection ?: AddAudioCollectionRsp()
                CollectionCreateResult(
                    cid = rsp.cid,
                    modifyTime = rsp.collectTime,
                )
            }
        }
    }

    /**
     * Modifies an existing collection item's metadata, summary, and content (`cmd 20012`),
     * optionally uploading and appending new [CollectionMediaAttachment.Image] / [CollectionMediaAttachment.File]
     * attachments to rich-media items.
     */
    public suspend fun editItem(
        item: CollectionItem,
        content: CollectionContent,
        mediaUploads: List<CollectionMediaAttachment> = emptyList(),
    ): CollectionEditResult {
        require(item.cid.isNotEmpty()) { "cid must not be empty" }
        val (infoReq, contentReq) = if (mediaUploads.isEmpty()) {
            item.toReqPb() to content.toReqPb()
        } else {
            val uploaded = uploadEmbeddedAttachments(mediaUploads)
            val baseInfo = item.toReqPb()
            val baseContent = content.toReqPb()
            val baseSummary = baseInfo.summary
            val existingRmSummary = baseSummary?.richMediaSummary
            val mergedSummary = if (existingRmSummary != null) {
                CollectionSummaryReqPb(
                    textSummary = baseSummary.textSummary,
                    linkSummary = baseSummary.linkSummary,
                    gallerySummary = baseSummary.gallerySummary,
                    audioSummary = baseSummary.audioSummary,
                    videoSummary = baseSummary.videoSummary,
                    fileSummary = baseSummary.fileSummary,
                    locationSummary = baseSummary.locationSummary,
                    richMediaSummary = CollectionRichMediaSummaryReqPb(
                        title = existingRmSummary.title,
                        subTitle = existingRmSummary.subTitle,
                        brief = existingRmSummary.brief,
                        picList = existingRmSummary.picList + uploaded.pics,
                        contentType = existingRmSummary.contentType,
                        originalUri = existingRmSummary.originalUri,
                        publisher = existingRmSummary.publisher,
                        richMediaVersion = existingRmSummary.richMediaVersion,
                    ),
                )
            } else {
                baseSummary
            }
            val updatedInfo = CollectionInfoReqPb(
                cid = baseInfo.cid,
                type = baseInfo.type,
                status = baseInfo.status,
                author = baseInfo.author,
                bid = baseInfo.bid,
                srcAppId = baseInfo.srcAppId,
                srcAppVer = baseInfo.srcAppVer,
                category = baseInfo.category,
                createTime = baseInfo.createTime,
                collectTime = baseInfo.collectTime,
                modifyTime = baseInfo.modifyTime,
                sequence = baseInfo.sequence,
                bizKey = baseInfo.bizKey,
                bizDataList = baseInfo.bizDataList,
                summary = mergedSummary,
                isFavorite = baseInfo.isFavorite,
                starTime = baseInfo.starTime,
                shareUrl = baseInfo.shareUrl,
                originalAppId = baseInfo.originalAppId,
                customGroupId = baseInfo.customGroupId,
                securityBeat = baseInfo.securityBeat,
                qzoneUgcKey = baseInfo.qzoneUgcKey,
            )
            val existingRmContent = baseContent.richMediaContent
            val appendedHtml = wrapRichMediaSections(uploaded.htmlFragments)
            val mergedRawData = when {
                existingRmContent == null || existingRmContent.rawData.isEmpty() -> appendedHtml
                appendedHtml.isEmpty() -> existingRmContent.rawData
                else -> existingRmContent.rawData + appendedHtml
            }
            val updatedContent = CollectionContentReqPb(
                textContent = baseContent.textContent,
                audioContent = baseContent.audioContent,
                locationContent = baseContent.locationContent,
                richMediaContent = CollectionRichMediaContentReqPb(
                    rawData = mergedRawData,
                    bizDataList = existingRmContent?.bizDataList ?: emptyList(),
                    picList = (existingRmContent?.picList ?: emptyList()) + uploaded.pics,
                    fileList = (existingRmContent?.fileList ?: emptyList()) + uploaded.files,
                ),
            )
            updatedInfo to updatedContent
        }
        val rspBody = client.weiyunCollector.request(
            cmd = WeiyunCollectorCmd.MOD_COLLECTION,
            reqBody = WeiyunReqMsgBody(
                modCollection = ModCollectionReq(
                    info = infoReq,
                    content = contentReq,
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

    private fun defaultAuthorReqPb(): CollectionAuthorReqPb = CollectionAuthorReqPb(
        type = AUTHOR_TYPE_UIN,
        numId = client.uin,
        strId = "",
        groupId = 0L,
        groupName = "",
        uid = client.uid,
    )

    private fun buildDefaultCommonInfo(
        category: Int,
        customGroupId: Int,
        bizDataList: List<String> = emptyList(),
    ): CollectionCommonInfoReqPb {
        val nowMs = Clock.System.now().toEpochMilliseconds()
        return CollectionCommonInfoReqPb(
            bid = DEFAULT_BID,
            category = category,
            author = defaultAuthorReqPb(),
            createTime = nowMs,
            sequence = nowMs,
            bizKey = "",
            bizDataList = bizDataList,
            originalAppId = 0,
            customGroupId = customGroupId,
            qzoneUgcKey = "",
        )
    }

    private suspend fun uploadEmbeddedAttachments(
        attachments: List<CollectionMediaAttachment>,
    ): UploadedEmbeddedAttachments {
        if (attachments.isEmpty()) {
            return UploadedEmbeddedAttachments(emptyList(), emptyList(), emptyList())
        }
        val pics = mutableListOf<PendingPicUpload>()
        val files = mutableListOf<PendingFileUpload>()
        val order = mutableListOf<Pair<Boolean, Int>>() // true = pic, false = file

        for (attachment in attachments) {
            when (attachment) {
                is CollectionMediaAttachment.Image -> {
                    val idx = pics.size
                    pics += PendingPicUpload(
                        source = attachment.source,
                        fileName = attachment.fileName,
                        note = attachment.note,
                        width = attachment.width,
                        height = attachment.height,
                    )
                    order += true to idx
                }

                is CollectionMediaAttachment.File -> {
                    require(attachment.fileName.isNotEmpty()) {
                        "fileName must not be empty for embedded file attachments"
                    }
                    val idx = files.size
                    files += PendingFileUpload(
                        source = attachment.source,
                        fileName = attachment.fileName,
                    )
                    order += false to idx
                }

                is CollectionMediaAttachment.Video,
                is CollectionMediaAttachment.Audio -> {
                    throw IllegalArgumentException(
                        "Only Image and File attachments can be embedded in rich-media collections; use createMediaItem() for ${attachment::class.simpleName}",
                    )
                }
            }
        }

        val uploaded = uploadResources(pics = pics, files = files)
        val fragments = order.map { (isPic, idx) ->
            if (isPic) {
                buildPicImgHtml(uploaded.pics[idx])
            } else {
                buildFileObjectHtml(uploaded.files[idx])
            }
        }
        return UploadedEmbeddedAttachments(
            pics = uploaded.pics,
            files = uploaded.files,
            htmlFragments = fragments,
        )
    }

    @OptIn(ExperimentalUuidApi::class)
    private suspend fun uploadResources(
        pics: List<PendingPicUpload>,
        files: List<PendingFileUpload>,
    ): UploadedResources {
        if (pics.isEmpty() && files.isEmpty()) {
            return UploadedResources(emptyList(), emptyList())
        }
        val author = defaultAuthorReqPb()

        val preparedPics = pics.map { pic ->
            val meta = MediaSourceMetadata.from(pic.source)
            require(meta.size <= Int.MAX_VALUE.toLong()) {
                "Collection picture size exceeds 32-bit limit: ${meta.size}"
            }
            val picId = Uuid.random().toString()
            val name = pic.fileName.ifEmpty { "${meta.md5.toLowerHex()}.jpg" }
            PreparedPicUpload(
                source = pic.source,
                metadata = meta,
                req = CollectionPicInfoReqPb(
                    uri = "",
                    md5 = meta.md5,
                    sha1 = meta.sha1,
                    name = name,
                    note = pic.note,
                    width = pic.width,
                    height = pic.height,
                    size = meta.size.toInt(),
                    type = PIC_TYPE_LOCAL,
                    owner = author,
                    picId = picId,
                ),
            )
        }

        val preparedFiles = files.map { file ->
            val meta = MediaSourceMetadata.from(file.source)
            PreparedFileUpload(
                source = file.source,
                metadata = meta,
                req = CollectionFileInfoReqPb(
                    src = FILE_SRC_WEIYUN,
                    uid = client.uin,
                    bid = DEFAULT_BID,
                    fid = "",
                    name = file.fileName,
                    size = meta.size,
                    md5 = meta.md5,
                    sha1 = meta.sha1,
                    category = 0,
                    ntUid = client.uid,
                ),
            )
        }

        val rspBody = client.weiyunCollector.request(
            cmd = WeiyunCollectorCmd.FAST_UPLOAD_RESOURCE,
            reqBody = WeiyunReqMsgBody(
                fastUploadResource = FastUploadResourceReq(
                    picList = preparedPics.map { it.req },
                    fileList = preparedFiles.map { it.req },
                    hostFlag = 1,
                    httpsFlag = 1,
                ),
            ),
        )
        val fastRsp = rspBody.fastUploadResource ?: throw ServiceException(
            cmd = "weiyun.collector.${WeiyunCollectorCmd.FAST_UPLOAD_RESOURCE}",
            retCode = -1,
            extra = "Missing FastUploadResource response",
        )
        if (fastRsp.picList.size < preparedPics.size || fastRsp.fileList.size < preparedFiles.size) {
            throw ServiceException(
                cmd = "weiyun.collector.${WeiyunCollectorCmd.FAST_UPLOAD_RESOURCE}",
                retCode = -1,
                extra = "FastUploadResource response count mismatch: pics=${fastRsp.picList.size}/${preparedPics.size}, files=${fastRsp.fileList.size}/${preparedFiles.size}",
            )
        }

        val finalPics = preparedPics.mapIndexed { idx, prepared ->
            val picRsp = fastRsp.picList[idx]
            val svr = picRsp.picInfo
            val req = prepared.req
            val merged = CollectionPicInfoReqPb(
                uri = svr?.uri?.ifEmpty { req.uri } ?: req.uri,
                md5 = svr?.md5?.takeIf { it.isNotEmpty() } ?: req.md5,
                sha1 = svr?.sha1?.takeIf { it.isNotEmpty() } ?: req.sha1,
                name = svr?.name?.ifEmpty { req.name } ?: req.name,
                note = req.note.ifEmpty { svr?.note.orEmpty() },
                width = svr?.width?.takeIf { it > 0 } ?: req.width,
                height = svr?.height?.takeIf { it > 0 } ?: req.height,
                size = svr?.size?.takeIf { it > 0 } ?: req.size,
                type = req.type,
                owner = req.owner,
                picId = svr?.picId?.ifEmpty { req.picId } ?: req.picId,
            )
            if (picRsp.status != 0) {
                CollectionMediaUploader.uploadPic(
                    client = client,
                    source = prepared.source,
                    sha1 = prepared.metadata.sha1,
                    picId = merged.picId,
                )
            }
            merged
        }

        val finalFiles = preparedFiles.mapIndexed { idx, prepared ->
            val fileRsp = fastRsp.fileList[idx]
            val svr = fileRsp.fileInfo
            val uploadInfo = fileRsp.uploadInfo
            if (fileRsp.errMsg.isNotEmpty() || (fileRsp.status != 0 && uploadInfo == null)) {
                throw ServiceException(
                    cmd = "weiyun.collector.${WeiyunCollectorCmd.FAST_UPLOAD_RESOURCE}",
                    retCode = fileRsp.status,
                    extra = fileRsp.errMsg.ifEmpty {
                        "FastUploadResource failed for file '${prepared.req.name}' (status=${fileRsp.status})"
                    },
                )
            }
            val req = prepared.req
            val resolvedFid = svr?.fid?.ifEmpty { uploadInfo?.fid.orEmpty() }
                ?: uploadInfo?.fid.orEmpty()
            val merged = CollectionFileInfoReqPb(
                src = svr?.src?.takeIf { it != 0 } ?: req.src,
                uid = svr?.uid?.takeIf { it != 0L } ?: req.uid,
                bid = svr?.bid?.takeIf { it != 0 } ?: req.bid,
                fid = resolvedFid,
                name = svr?.name?.ifEmpty { req.name } ?: req.name,
                size = svr?.size?.takeIf { it > 0L } ?: req.size,
                md5 = svr?.md5?.takeIf { it.isNotEmpty() } ?: req.md5,
                sha1 = svr?.sha1?.takeIf { it.isNotEmpty() } ?: req.sha1,
                category = svr?.category?.takeIf { it != 0 } ?: req.category,
                ntUid = svr?.ntUid?.ifEmpty { req.ntUid } ?: req.ntUid,
            )
            if (fileRsp.status != 0) {
                checkNotNull(uploadInfo) {
                    "FastUploadResource returned status=${fileRsp.status} without uploadInfo for file '${req.name}'"
                }
                check(merged.fid.isNotEmpty()) {
                    "FastUploadResource returned empty fid for file '${req.name}'"
                }
                CollectionMediaUploader.uploadFile(
                    client = client,
                    source = prepared.source,
                    sha1 = prepared.metadata.sha1,
                    fid = merged.fid,
                    uploadInfo = uploadInfo,
                )
            }
            merged
        }

        return UploadedResources(pics = finalPics, files = finalFiles)
    }

    private class PendingPicUpload(
        val source: MediaSource,
        val fileName: String,
        val note: String,
        val width: Int,
        val height: Int,
    )

    private class PendingFileUpload(
        val source: MediaSource,
        val fileName: String,
    )

    private class PreparedPicUpload(
        val source: MediaSource,
        val metadata: MediaSourceMetadata,
        val req: CollectionPicInfoReqPb,
    )

    private class PreparedFileUpload(
        val source: MediaSource,
        val metadata: MediaSourceMetadata,
        val req: CollectionFileInfoReqPb,
    )

    private class UploadedResources(
        val pics: List<CollectionPicInfoReqPb>,
        val files: List<CollectionFileInfoReqPb>,
    )

    private class UploadedEmbeddedAttachments(
        val pics: List<CollectionPicInfoReqPb>,
        val files: List<CollectionFileInfoReqPb>,
        val htmlFragments: List<String>,
    )

    internal companion object {
        internal const val DEFAULT_BID: Int = 1
        internal const val DEFAULT_CREATE_CATEGORY: Int = 2 // kQQCreate
        internal const val AUTHOR_TYPE_UIN: Int = 1 // kUin
        internal const val PIC_TYPE_LOCAL: Int = 1
        internal const val FILE_SRC_WEIYUN: Int = 1
        internal const val VIDEO_PREVIEW_TYPE_PIC: Int = 1
        internal const val VIDEO_STORE_TYPE_WEIYUN: Int = 1

        internal fun formatPicUriForHtml(uri: String): String = when {
            uri.isEmpty() -> ""
            uri.endsWith("/") -> "${uri}0"
            else -> "$uri/0"
        }

        internal fun buildPicImgHtml(pic: CollectionPicInfoReqPb): String {
            val src = escapeHtmlAttribute(formatPicUriForHtml(pic.uri))
            return "<img src=\"$src\" style=\"max-width:100%\" />"
        }

        internal fun buildFileObjectHtml(file: CollectionFileInfoReqPb): String {
            val fid = escapeHtmlAttribute(file.fid)
            val name = escapeHtmlAttribute(file.name)
            val md5Hex = file.md5.toLowerHex()
            val sha1Hex = file.sha1.toLowerHex()
            return "<object fid=\"$fid\" name=\"$name\" customtype=\"file\" class='file-wrapper' " +
                    "src=\"${file.src}\" uid=\"${file.uid}\" bid=\"${file.bid}\" size=\"${file.size}\" " +
                    "md5=\"$md5Hex\" sha1=\"$sha1Hex\" category=\"${file.category}\" path=\"\" duration='0' " +
                    "type=\"QQ/GFCtrlWrapper\"><span>$name</span></object>"
        }

        internal fun wrapRichMediaSections(sections: List<String>): String {
            if (sections.isEmpty()) return ""
            return buildString {
                sections.forEachIndexed { index, body ->
                    if (index == sections.lastIndex) {
                        append("<div class=\"section last\">")
                    } else {
                        append("<div class=\"section\">")
                    }
                    append(body)
                    append("</div>")
                }
            }
        }

        private fun escapeHtmlAttribute(value: String): String = buildString(value.length) {
            for (ch in value) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&#39;")
                    else -> append(ch)
                }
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
    type = CollectionItem.Type.fromRawValue(type),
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
        CollectionSummary.Text(
            brief = it.brief,
            hasEmoji = it.hasEmoji,
        )
    },
    link = linkSummary?.let {
        CollectionSummary.Link(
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
        CollectionSummary.Gallery(
            picList = it.picList.map { pic -> pic.toModel() },
            notes = it.notes,
        )
    },
    audio = audioSummary?.let {
        CollectionSummary.Audio(
            duration = it.duration,
            stt = it.stt,
            note = it.note,
        )
    },
    video = videoSummary?.let {
        CollectionSummary.Video(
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
        CollectionSummary.File(
            fileInfo = it.fileInfo?.toModel(),
            srcFileInfo = it.srcFileInfo?.toModel(),
        )
    },
    location = locationSummary?.let {
        CollectionSummary.Location(
            name = it.name,
            latitude = it.latitude,
            longitude = it.longitude,
            altitude = it.altitude,
            address = it.address,
            note = it.note,
        )
    },
    richMedia = richMediaSummary?.let {
        CollectionSummary.RichMedia(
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
        CollectionContent.Text(
            data = it.data,
            hasEmoji = it.hasEmoji,
        )
    },
    audio = audioContent?.let {
        CollectionContent.Audio(data = it.data)
    },
    richMedia = richMediaContent?.let { content ->
        CollectionContent.RichMedia(
            sections = content.richMedia?.sections?.map { section ->
                CollectionContent.RichMedia.Section(
                    items = section.items.map { item ->
                        CollectionContent.RichMedia.Item(
                            type = item.type,
                            paragraph = item.paragraph?.let { p ->
                                CollectionContent.RichMedia.Paragraph(
                                    text = p.text,
                                    style = p.style?.let { s ->
                                        CollectionContent.RichMedia.Style(
                                            style1 = s.color,
                                            style2 = s.fontFamily,
                                            style3 = s.fontWeight,
                                            style4 = s.fontSize,
                                        )
                                    },
                                )
                            },
                            anchor = item.anchor?.let { a ->
                                CollectionContent.RichMedia.Anchor(
                                    text = a.desc,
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
    srcAppId = 0,
    srcAppVer = "",
    category = category,
    createTime = createTime,
    collectTime = collectTime,
    modifyTime = modifyTime,
    sequence = sequence,
    bizKey = bizKey,
    bizDataList = bizDataList,
    summary = summary?.toReqPb(),
    isFavorite = false,
    starTime = 0L,
    shareUrl = shareUrl,
    originalAppId = 0,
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
