package org.ntqqrev.acidify.internal.message

import dev.karmakrafts.kompress.Deflater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.json.message.ForwardJsonPayload
import org.ntqqrev.acidify.internal.json.message.lightAppJsonModule
import org.ntqqrev.acidify.internal.proto.message.CommonMessage
import org.ntqqrev.acidify.internal.proto.message.ContentHead
import org.ntqqrev.acidify.internal.proto.message.Elem
import org.ntqqrev.acidify.internal.proto.message.MessageBody
import org.ntqqrev.acidify.internal.proto.message.RichText
import org.ntqqrev.acidify.internal.proto.message.RoutingHead
import org.ntqqrev.acidify.internal.proto.message.elem.CommonElem
import org.ntqqrev.acidify.internal.proto.message.elem.Face
import org.ntqqrev.acidify.internal.proto.message.elem.LightAppElem
import org.ntqqrev.acidify.internal.proto.message.elem.MarketFace
import org.ntqqrev.acidify.internal.proto.message.elem.SourceMsg
import org.ntqqrev.acidify.internal.proto.message.elem.Text
import org.ntqqrev.acidify.internal.proto.message.extra.QBigFaceExtra
import org.ntqqrev.acidify.internal.proto.message.extra.QSmallFaceExtra
import org.ntqqrev.acidify.internal.proto.message.extra.SourceMsgResvAttr
import org.ntqqrev.acidify.internal.proto.message.extra.TextResvAttr
import org.ntqqrev.acidify.internal.proto.message.media.FileId
import org.ntqqrev.acidify.internal.proto.message.media.MsgInfo
import org.ntqqrev.acidify.internal.proto.message.media.UploadResp
import org.ntqqrev.acidify.internal.service.message.FetchFriendMessages
import org.ntqqrev.acidify.internal.service.message.FetchGroupMessages
import org.ntqqrev.acidify.internal.service.message.RichMediaUpload
import org.ntqqrev.acidify.internal.service.message.SendLongMsg
import org.ntqqrev.acidify.internal.service.system.FetchFaceDetail
import org.ntqqrev.acidify.internal.service.system.FetchUserInfo
import org.ntqqrev.acidify.internal.util.MediaSourceMetadata
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.model.message.MessageScene
import org.ntqqrev.acidify.model.message.OutgoingSegment
import org.ntqqrev.acidify.spi.MediaSource
import kotlin.io.encoding.Base64
import kotlin.random.Random

internal class MessageBuildingContext(
    val client: AcidifyClient<*>,
    val scene: MessageScene,
    val peerUin: Long,
    val peerUid: String,
    val segments: List<OutgoingSegment>,
    private val nestedForwardCollector: NestedForwardCollector? = null,
    private val uploadSemaphore: Semaphore = Semaphore(4),
    private val onProgress: ((uploadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    private val forwardAvatarCache: ForwardAvatarCache = ForwardAvatarCache(),
    private val forwardSourceGroupUin: Long? = null,
) {
    var rootForwardResId: String? = null
        private set

    internal class NestedForwardCollector {
        private val mutex = Mutex()
        private val items = linkedMapOf<String, List<CommonMessage>>()

        suspend fun put(fileName: String, messages: List<CommonMessage>) {
            mutex.withLock {
                items[fileName] = messages
            }
        }

        suspend fun snapshot(): Map<String, List<CommonMessage>> = mutex.withLock {
            items.toMap()
        }
    }

    internal class ForwardAvatarCache {
        private val mutex = Mutex()
        private val avatars = mutableMapOf<Long, String>()

        suspend fun getOrResolve(client: AcidifyClient<*>, uin: Long): String {
            if (uin <= 0L) return ""
            mutex.withLock { avatars[uin] }?.let { return it }
            val url = try {
                client.callService(FetchUserInfo.AvatarByUin, uin)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ""
            }
            if (url.isNotEmpty()) {
                mutex.withLock {
                    avatars[uin] = url
                }
            }
            return url
        }
    }

    private val logger = client.createLogger("MessageBuildingContext")

    // Deferred until build() so that async work is bound to the caller's coroutine scope.
    private val elemsList = mutableListOf<suspend () -> List<Elem>>()

    private fun addAsync(elem: suspend () -> Elem) {
        elemsList += { listOf(elem()) }
    }

    private fun addMultipleAsync(elems: suspend () -> List<Elem>) {
        elemsList += elems
    }

    private suspend fun resolveUidOrThrow(uin: Long, groupHint: Long?): String {
        if (uin == client.uin && client.session.uid.isNotEmpty()) {
            return client.uid
        }
        return client.config.identityResolver.resolveUid(uin, groupHint)
            ?: throw NoSuchElementException("Cannot resolve uid for uin $uin")
    }

    private fun mergeProgressCallbacks(
        segmentCallback: ((Long, Long) -> Unit)?,
        contextCallback: ((Long, Long) -> Unit)?,
    ): ((Long, Long) -> Unit)? = when {
        segmentCallback != null && contextCallback != null -> { uploaded, total ->
            segmentCallback.invoke(uploaded, total)
            contextCallback.invoke(uploaded, total)
        }

        else -> segmentCallback ?: contextCallback
    }

    private fun resolveSliceUploadAppId(
        uploadResp: UploadResp,
        subFileType: Int,
        fallbackAppId: Int,
    ): Int {
        if (uploadResp.msgInfoBuf.isEmpty()) return fallbackAppId
        return runCatching {
            val msgInfo = uploadResp.msgInfoBuf.pbDecode<MsgInfo>()
            val body = msgInfo.msgInfoBody.firstOrNull { it.index.subType == subFileType }
                ?: if (subFileType == 0) msgInfo.msgInfoBody.firstOrNull() else null
            val index = body?.index ?: return@runCatching fallbackAppId
            if (index.appId > 0) return@runCatching index.appId
            if (index.fileUuid.isNotEmpty()) {
                val remainder = index.fileUuid.length % 4
                val paddedLen = if (remainder == 0) index.fileUuid.length else index.fileUuid.length + (4 - remainder)
                val normalized = index.fileUuid
                    .replace('-', '+')
                    .replace('_', '/')
                    .padEnd(paddedLen, '=')
                val decoded = Base64.decode(normalized).pbDecode<FileId>()
                if (decoded.appId > 0) return@runCatching decoded.appId
            }
            fallbackAppId
        }.getOrDefault(fallbackAppId)
    }

    private suspend fun uploadRichMediaWithFallback(
        label: String,
        uKey: String,
        appId: Int,
        source: MediaSource,
        size: Long,
        onProgress: ((Long, Long) -> Unit)? = null,
        highwayFallback: suspend () -> Unit,
    ) {
        try {
            client.sliceUpload.uploadFile(
                uKey = uKey,
                appId = appId,
                source = source,
                size = size,
                onProgress = onProgress,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.w(e) { "$label SliceUpload failed (appId=$appId), falling back to Highway BDH upload" }
            highwayFallback()
        }
    }

    private fun OutgoingSegment.Text.build() = addAsync {
        Elem(text = Text(textMsg = text))
    }

    private fun OutgoingSegment.Mention.build() = addAsync {
        val displayName = if (name.startsWith("@")) name else "@$name"
        if (nestedForwardCollector != null) {
            return@addAsync Elem(text = Text(textMsg = displayName))
        }
        val memberUid = if (uin != null) {
            resolveUidOrThrow(
                uin = uin,
                groupHint = if (scene == MessageScene.GROUP) peerUin else null,
            )
        } else {
            ""
        }
        Elem(
            text = Text(
                textMsg = displayName,
                pbReserve = TextResvAttr(
                    atType = if (uin == null) 1 else 2,
                    atMemberUin = uin ?: 0L,
                    atMemberUid = memberUid,
                ).pbEncode(),
            )
        )
    }

    private fun OutgoingSegment.Face.build() = addAsync {
        val needsFaceDetail = (isLarge && (faceId == 5 || faceId >= 260)) || faceId >= 260
        val faceDetail = if (needsFaceDetail) {
            val fromProvider = try {
                client.config.faceDetailProvider.getFaceDetail(faceId.toString())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            fromProvider ?: try {
                client.callService(FetchFaceDetail, FetchFaceDetail.Req.byEmojiId(faceId.toString())).face
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }

        when {
            isLarge && (faceId == 5 || faceId >= 260) -> {
                if (faceDetail == null) {
                    if (nestedForwardCollector != null) {
                        return@addAsync Elem(text = Text(textMsg = "[表情]"))
                    }
                    throw IllegalArgumentException("Face detail not found for faceId=$faceId")
                }
                Elem(
                    commonElem = CommonElem(
                        serviceType = 37,
                        pbElem = QBigFaceExtra(
                            aniStickerPackId = faceDetail.aniStickerPackId.toString(),
                            aniStickerId = faceDetail.aniStickerId.toString(),
                            faceId = faceId,
                            field4 = 1,
                            aniStickerType = faceDetail.aniStickerType,
                            field6 = "",
                            preview = faceDetail.qDes,
                            field9 = 1,
                        ).pbEncode(),
                        businessType = faceDetail.aniStickerType,
                    )
                )
            }

            faceId >= 260 -> {
                if (faceDetail == null) {
                    if (nestedForwardCollector != null) {
                        return@addAsync Elem(text = Text(textMsg = "[表情]"))
                    }
                    throw IllegalArgumentException("Face detail not found for faceId=$faceId")
                }
                Elem(
                    commonElem = CommonElem(
                        serviceType = 33,
                        pbElem = QSmallFaceExtra(
                            faceId = faceId,
                            text = faceDetail.qDes,
                            compatText = faceDetail.qDes,
                        ).pbEncode(),
                        businessType = faceDetail.aniStickerType,
                    )
                )
            }

            else -> Elem(face = Face(index = faceId))
        }
    }

    private suspend fun buildForwardReplyElem(
        sequence: Long,
        quote: OutgoingSegment.Reply.Quote,
    ): Elem {
        val quoteSegments = quote.segments.mapNotNull { seg ->
            when (seg) {
                is OutgoingSegment.Reply -> null
                is OutgoingSegment.Forward -> OutgoingSegment.Text(seg.prompt.ifEmpty { "[聊天记录]" })
                else -> seg
            }
        }
        val quotedElems = if (quoteSegments.isEmpty()) {
            emptyList()
        } else {
            MessageBuildingContext(
                client = client,
                scene = scene,
                peerUin = peerUin,
                peerUid = peerUid,
                segments = quoteSegments,
                nestedForwardCollector = nestedForwardCollector,
                uploadSemaphore = uploadSemaphore,
                onProgress = onProgress,
                forwardAvatarCache = forwardAvatarCache,
                forwardSourceGroupUin = forwardSourceGroupUin,
            ).build()
        }

        val senderUin = quote.senderUin.coerceAtLeast(0L)
        val quotedSenderUid = when {
            !quote.senderUid.isNullOrEmpty() -> quote.senderUid
            senderUin == client.uin && client.session.uid.isNotEmpty() -> client.uid
            senderUin > 0L -> try {
                client.config.identityResolver.resolveUid(
                    uin = senderUin,
                    groupHint = forwardSourceGroupUin ?: if (scene == MessageScene.GROUP) peerUin else null,
                ).orEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ""
            }

            else -> ""
        }

        val normalizedSeq = sequence.coerceAtLeast(0L)
        val normalizedTime = quote.timestamp.coerceAtLeast(0L)
        val friendSequence = if (scene == MessageScene.FRIEND) normalizedSeq else 0L
        val pbReserve = if (quotedSenderUid.isNotEmpty() || friendSequence > 0L) {
            SourceMsg.PbReserve(
                senderUid = quotedSenderUid,
                friendSequence = friendSequence,
            ).pbEncode()
        } else {
            byteArrayOf()
        }

        val senderName = quote.senderName?.takeIf { it.isNotEmpty() }
        val embeddedSrcMsg = senderName?.let { name ->
            CommonMessage(
                routingHead = RoutingHead(
                    fromUin = senderUin,
                    fromUid = quotedSenderUid,
                    commonC2C = if (scene == MessageScene.FRIEND) {
                        RoutingHead.CommonC2C(name = name)
                    } else {
                        null
                    },
                    group = if (scene == MessageScene.GROUP) {
                        RoutingHead.CommonGroup(
                            groupCode = peerUin,
                            groupCard = name,
                            groupCardType = 2,
                        )
                    } else {
                        null
                    },
                ),
                contentHead = ContentHead(
                    type = when (scene) {
                        MessageScene.FRIEND -> 166
                        MessageScene.GROUP -> 82
                        MessageScene.TEMP -> 141
                    },
                    sequence = normalizedSeq,
                    time = normalizedTime,
                    clientSequence = normalizedSeq,
                ),
            ).pbEncode()
        }

        return Elem(
            srcMsg = SourceMsg(
                origSeqs = if (normalizedSeq > 0L) listOf(normalizedSeq) else emptyList(),
                senderUin = senderUin,
                time = normalizedTime,
                flag = 0,
                elems = quotedElems,
                pbReserve = pbReserve,
                srcMsg = embeddedSrcMsg,
            )
        )
    }

    private fun OutgoingSegment.Reply.build() = addMultipleAsync {
        if (nestedForwardCollector != null) {
            val quoteSnapshot = quote
            if (quoteSnapshot == null) {
                logger.w {
                    "Nested forward does not support quoting original message sequence without a quote snapshot; ignoring Reply(seq=$sequence)"
                }
                return@addMultipleAsync emptyList()
            }
            return@addMultipleAsync listOf(buildForwardReplyElem(sequence, quoteSnapshot))
        }
        val rawReplied = when (scene) {
            MessageScene.FRIEND -> client.callService(
                FetchFriendMessages,
                FetchFriendMessages.Req(peerUid, sequence, sequence),
            ).firstOrNull()

            MessageScene.GROUP -> client.callService(
                FetchGroupMessages,
                FetchGroupMessages.Req(peerUin, sequence, sequence),
            ).firstOrNull()

            MessageScene.TEMP -> throw IllegalArgumentException("Unsupported message scene: $scene")
        }
        val replied = rawReplied?.let { MessageParser.parseIncoming(client, it) }

        if (replied == null) {
            logger.w { "Cannot reply to message: target not found (seq=$sequence)" }
            return@addMultipleAsync emptyList()
        }

        val rawElems = rawReplied.messageBody.richText.elems
        val quotedElems = buildList(rawElems.size) {
            var index = 0
            while (index < rawElems.size) {
                val elem = rawElems[index]
                val srcMsg = elem.srcMsg
                if (srcMsg != null) {
                    // Strip nested quote and its companion elements to prevent recursive quote chains
                    // or duplicate companion mentions in quote previews.
                    index += 1 + IncomingSegmentFactory.Reply.companionElemCount(rawElems, index + 1, scene, srcMsg)
                    continue
                }
                if (elem.commonElem?.serviceType == 38) {
                    // Omit reaction statistics metadata from the quoted preview.
                    index++
                    continue
                }
                this += elem
                index++
            }
        }

        val repliedSenderUid = replied.senderUid.ifEmpty {
            try {
                client.config.identityResolver.resolveUid(
                    replied.senderUin,
                    if (scene == MessageScene.GROUP) peerUin else null,
                ).orEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ""
            }
        }

        val srcMsgElem = Elem(
            srcMsg = SourceMsg(
                origSeqs = listOf(
                    if (scene == MessageScene.FRIEND) replied.clientSequence
                    else replied.sequence
                ),
                senderUin = replied.senderUin,
                time = replied.timestamp,
                flag = 0,
                elems = quotedElems,
                pbReserve = SourceMsgResvAttr(
                    oriMsgType = 2,
                    sourceMsgId = replied.messageUid,
                    senderUid = repliedSenderUid,
                ).pbEncode(),
            )
        )

        // Group replies carry an extra @mention elem so clients render the target's nickname by uid.
        if (scene == MessageScene.GROUP) {
            listOf(
                srcMsgElem,
                Elem(
                    text = Text(
                        textMsg = "@${replied.senderUin}",
                        pbReserve = TextResvAttr(
                            atType = 2,
                            atMemberUin = replied.senderUin,
                            atMemberUid = repliedSenderUid,
                        ).pbEncode(),
                    )
                ),
                Elem(text = Text(textMsg = " ")),
            )
        } else {
            listOf(srcMsgElem)
        }
    }

    private fun OutgoingSegment.Image.build() = addMultipleAsync {
        uploadSemaphore.withPermit {
            val metadata = MediaSourceMetadata.from(raw)
            val imageMd5 = metadata.md5.toHexString()
            val imageSha1 = metadata.sha1.toHexString()

            val uploadResp = when (scene) {
                MessageScene.FRIEND -> client.callService(
                    RichMediaUpload.PrivateImage,
                    RichMediaUpload.ImageUploadRequest(
                        imageSize = metadata.size,
                        imageMd5 = imageMd5,
                        imageSha1 = imageSha1,
                        imageExt = ".${format.ext}",
                        width = width,
                        height = height,
                        picFormat = format.underlying,
                        subType = subType.underlying,
                        textSummary = summary,
                    ),
                )

                MessageScene.GROUP -> client.callService(
                    RichMediaUpload.GroupImage,
                    RichMediaUpload.ImageUploadRequest(
                        imageSize = metadata.size,
                        imageMd5 = imageMd5,
                        imageSha1 = imageSha1,
                        imageExt = ".${format.ext}",
                        width = width,
                        height = height,
                        picFormat = format.underlying,
                        subType = subType.underlying,
                        textSummary = summary,
                        groupUin = peerUin,
                    ),
                )

                MessageScene.TEMP -> throw IllegalArgumentException("Unsupported message scene: $scene")
            }

            if (uploadResp.uKey.isNotEmpty()) {
                val appId = resolveSliceUploadAppId(
                    uploadResp = uploadResp,
                    subFileType = 0,
                    fallbackAppId = if (scene == MessageScene.FRIEND) 1406 else 1407,
                )
                uploadRichMediaWithFallback(
                    label = "Image",
                    uKey = uploadResp.uKey,
                    appId = appId,
                    source = raw,
                    size = metadata.size,
                    onProgress = onProgress,
                ) {
                    client.highway.uploadImage(
                        imageSource = raw,
                        imageSize = metadata.size,
                        imageMd5 = metadata.md5,
                        imageSha1 = metadata.sha1,
                        uploadResp = uploadResp,
                        messageScene = scene,
                        onProgress = onProgress,
                    )
                }
            } else {
                logger.d { "Image uKey is empty; server already has this asset, skipping upload" }
                onProgress?.invoke(metadata.size, metadata.size)
            }

            val msgInfoBuf = uploadResp.msgInfoBuf
            val businessType = when (scene) {
                MessageScene.FRIEND -> 10
                MessageScene.GROUP -> 20
                MessageScene.TEMP -> throw IllegalArgumentException("Unsupported message scene: $scene")
            }

            buildList {
                when (scene) {
                    MessageScene.FRIEND -> this += Elem(notOnlineImage = uploadResp.compatQMsg)
                    MessageScene.GROUP -> this += Elem(customFace = uploadResp.compatQMsg)
                    MessageScene.TEMP -> {}
                }

                this += Elem(
                    commonElem = CommonElem(
                        serviceType = 48,
                        pbElem = msgInfoBuf,
                        businessType = businessType,
                    )
                )
            }
        }
    }

    private fun OutgoingSegment.Record.build() = addAsync {
        uploadSemaphore.withPermit {
            val metadata = MediaSourceMetadata.from(rawSilk)
            val recordMd5 = metadata.md5.toHexString()
            val recordSha1 = metadata.sha1.toHexString()

            val uploadResp = when (scene) {
                MessageScene.FRIEND -> client.callService(
                    RichMediaUpload.PrivateRecord,
                    RichMediaUpload.RecordUploadRequest(
                        audioSize = metadata.size,
                        audioMd5 = recordMd5,
                        audioSha1 = recordSha1,
                        audioDuration = duration.toInt(),
                    ),
                )

                MessageScene.GROUP -> client.callService(
                    RichMediaUpload.GroupRecord,
                    RichMediaUpload.RecordUploadRequest(
                        audioSize = metadata.size,
                        audioMd5 = recordMd5,
                        audioSha1 = recordSha1,
                        audioDuration = duration.toInt(),
                        groupUin = peerUin,
                    ),
                )

                MessageScene.TEMP -> throw IllegalArgumentException("Unsupported message scene: $scene")
            }

            if (uploadResp.uKey.isNotEmpty()) {
                val appId = resolveSliceUploadAppId(
                    uploadResp = uploadResp,
                    subFileType = 0,
                    fallbackAppId = if (scene == MessageScene.FRIEND) 1402 else 1403,
                )
                uploadRichMediaWithFallback(
                    label = "Record",
                    uKey = uploadResp.uKey,
                    appId = appId,
                    source = rawSilk,
                    size = metadata.size,
                    onProgress = onProgress,
                ) {
                    client.highway.uploadRecord(
                        recordSource = rawSilk,
                        recordSize = metadata.size,
                        recordMd5 = metadata.md5,
                        recordSha1 = metadata.sha1,
                        uploadResp = uploadResp,
                        messageScene = scene,
                        onProgress = onProgress,
                    )
                }
            } else {
                logger.d { "Record uKey is empty; server already has this asset, skipping upload" }
                onProgress?.invoke(metadata.size, metadata.size)
            }

            val msgInfoBuf = uploadResp.msgInfoBuf
            val businessType = when (scene) {
                MessageScene.FRIEND -> 12
                MessageScene.GROUP -> 22
                MessageScene.TEMP -> throw IllegalArgumentException("Unsupported message scene: $scene")
            }

            Elem(
                commonElem = CommonElem(
                    serviceType = 48,
                    pbElem = msgInfoBuf,
                    businessType = businessType,
                )
            )
        }
    }

    private fun OutgoingSegment.Video.build() = addAsync {
        uploadSemaphore.withPermit {
            val videoMetadata = MediaSourceMetadata.from(raw)
            val thumbMetadata = MediaSourceMetadata.from(thumb)
            val videoMd5 = videoMetadata.md5.toHexString()
            val videoSha1 = videoMetadata.sha1.toHexString()
            val thumbMd5 = thumbMetadata.md5.toHexString()
            val thumbSha1 = thumbMetadata.sha1.toHexString()
            val progressCallback = mergeProgressCallbacks(onProgress, this@MessageBuildingContext.onProgress)

            val uploadResp = when (scene) {
                MessageScene.FRIEND -> client.callService(
                    RichMediaUpload.PrivateVideo,
                    RichMediaUpload.VideoUploadRequest(
                        videoSize = videoMetadata.size,
                        videoMd5 = videoMd5,
                        videoSha1 = videoSha1,
                        videoWidth = width,
                        videoHeight = height,
                        videoDuration = duration.toInt(),
                        thumbnailSize = thumbMetadata.size,
                        thumbnailMd5 = thumbMd5,
                        thumbnailSha1 = thumbSha1,
                        thumbnailExt = thumbFormat.ext,
                        thumbnailPicFormat = thumbFormat.underlying,
                    ),
                )

                MessageScene.GROUP -> client.callService(
                    RichMediaUpload.GroupVideo,
                    RichMediaUpload.VideoUploadRequest(
                        videoSize = videoMetadata.size,
                        videoMd5 = videoMd5,
                        videoSha1 = videoSha1,
                        videoWidth = width,
                        videoHeight = height,
                        videoDuration = duration.toInt(),
                        thumbnailSize = thumbMetadata.size,
                        thumbnailMd5 = thumbMd5,
                        thumbnailSha1 = thumbSha1,
                        thumbnailExt = thumbFormat.ext,
                        thumbnailPicFormat = thumbFormat.underlying,
                        groupUin = peerUin,
                    ),
                )

                MessageScene.TEMP -> throw IllegalArgumentException("Unsupported message scene: $scene")
            }

            if (uploadResp.uKey.isNotEmpty()) {
                val videoAppId = resolveSliceUploadAppId(
                    uploadResp = uploadResp,
                    subFileType = 0,
                    fallbackAppId = if (scene == MessageScene.FRIEND) 1413 else 1415,
                )
                uploadRichMediaWithFallback(
                    label = "Video",
                    uKey = uploadResp.uKey,
                    appId = videoAppId,
                    source = raw,
                    size = videoMetadata.size,
                    onProgress = progressCallback,
                ) {
                    client.highway.uploadVideo(
                        videoSource = raw,
                        videoSize = videoMetadata.size,
                        videoMd5 = videoMetadata.md5,
                        videoSha1 = videoMetadata.sha1,
                        uploadResp = uploadResp,
                        messageScene = scene,
                        onProgress = progressCallback,
                    )
                }
            } else {
                logger.d { "Video uKey is empty; server already has this asset, skipping upload" }
                if (progressCallback != null) {
                    progressCallback(videoMetadata.size, videoMetadata.size)
                }
            }

            val thumbUKey = uploadResp.subFileInfos.firstOrNull()?.uKey.orEmpty()
            if (thumbUKey.isNotEmpty()) {
                val thumbAppId = resolveSliceUploadAppId(
                    uploadResp = uploadResp,
                    subFileType = 100,
                    fallbackAppId = if (scene == MessageScene.FRIEND) 1414 else 1416,
                )
                uploadRichMediaWithFallback(
                    label = "Video thumbnail",
                    uKey = thumbUKey,
                    appId = thumbAppId,
                    source = thumb,
                    size = thumbMetadata.size,
                ) {
                    client.highway.uploadVideoThumbnail(
                        thumbnailSource = thumb,
                        thumbnailSize = thumbMetadata.size,
                        thumbnailMd5 = thumbMetadata.md5,
                        thumbnailSha1 = thumbMetadata.sha1,
                        uploadResp = uploadResp,
                        messageScene = scene,
                    )
                }
            } else {
                logger.d { "Video thumbnail uKey is empty; server already has this asset, skipping upload" }
            }

            val msgInfoBuf = uploadResp.msgInfoBuf
            val businessType = when (scene) {
                MessageScene.FRIEND -> 11
                MessageScene.GROUP -> 21
                MessageScene.TEMP -> throw IllegalArgumentException("Unsupported message scene: $scene")
            }

            Elem(
                commonElem = CommonElem(
                    serviceType = 48,
                    pbElem = msgInfoBuf,
                    businessType = businessType,
                )
            )
        }
    }

    private fun OutgoingSegment.Forward.build() = addAsync {
        val outerThis = this@MessageBuildingContext
        val isRootForward = nestedForwardCollector == null
        val collector = nestedForwardCollector ?: NestedForwardCollector()
        val forwardCtx = Forward(outerThis, nodes, collector)
        val commonMessages = forwardCtx.build()
        val uuid = Random.nextBytes(16).let {
            "${it.sliceArray(0..3).toHexString()}-${it.sliceArray(4..5).toHexString()}-" +
                "${it.sliceArray(6..7).toHexString()}-${it.sliceArray(8..9).toHexString()}-" +
                it.sliceArray(10..15).toHexString()
        }

        // Flatten the entire forward tree into a single PbMultiMsgTransmit.items bundle.
        // Only the root calls SsoSendLongMsg once; nested cards leave resid empty and index by filename.
        val resId = if (isRootForward) {
            client.callService(
                SendLongMsg,
                SendLongMsg.Req(
                    scene = scene,
                    peerUin = peerUin,
                    peerUid = peerUid,
                    messages = commonMessages,
                    nestedForwardTrace = collector.snapshot(),
                ),
            ).also {
                rootForwardResId = it
            }
        } else {
            collector.put(uuid, commonMessages)
            ""
        }

        val lightApp = ForwardJsonPayload(
            config = buildJsonObject {
                put("autosize", 1)
                put("forward", 1)
                put("round", 1)
                put("type", "normal")
                put("width", 300)
            },
            meta = ForwardJsonPayload.Meta(
                detail = ForwardJsonPayload.Meta.Detail(
                    news = preview.map { text ->
                        ForwardJsonPayload.Meta.Detail.NewsItem(text)
                    },
                    resid = resId,
                    source = title,
                    summary = summary,
                    uniseq = uuid,
                )
            ),
            desc = "[聊天记录]",
            extra = JsonPrimitive(
                Json.encodeToString(
                    buildJsonObject {
                        put("filename", uuid)
                        put("tsum", nodes.size)
                    }
                )
            ),
            prompt = prompt,
            ver = "0.0.0.5",
            view = "contact",
        )
        val str = lightAppJsonModule.encodeToString(lightApp)
        val buffer = Buffer()
        buffer.writeByte(0x01)
        buffer.write(Deflater.deflate(str.encodeToByteArray(), raw = false))

        Elem(
            lightAppElem = LightAppElem(
                bytesData = buffer.readByteArray(),
            )
        )
    }

    private fun OutgoingSegment.MarketFace.build() = addAsync {
        Elem(
            marketFace = MarketFace(
                summary = summary,
                itemType = 6,
                info = 1,
                faceId = emojiId.hexToByteArray(),
                tabId = emojiPackageId,
                subType = 3,
                key = key,
                width = 300,
                height = 300,
                pbReserve = MarketFace.PbReserve(field8 = 1),
            )
        )
    }

    private fun OutgoingSegment.LightApp.build() = addAsync {
        val buffer = Buffer()
        buffer.writeByte(0x01)
        buffer.write(Deflater.deflate(jsonPayload.encodeToByteArray(), raw = false))
        Elem(
            lightAppElem = LightAppElem(
                bytesData = buffer.readByteArray(),
            )
        )
    }

    suspend fun build(): List<Elem> {
        segments.forEach {
            when (it) {
                is OutgoingSegment.Text -> it.build()
                is OutgoingSegment.Mention -> it.build()
                is OutgoingSegment.Face -> it.build()
                is OutgoingSegment.Reply -> it.build()
                is OutgoingSegment.Image -> it.build()
                is OutgoingSegment.Record -> it.build()
                is OutgoingSegment.Video -> it.build()
                is OutgoingSegment.Forward -> it.build()
                is OutgoingSegment.MarketFace -> it.build()
                is OutgoingSegment.LightApp -> it.build()
            }
        }
        return coroutineScope {
            elemsList.map { async { it() } }.awaitAll().flatten()
        }
    }

    internal class Forward(
        val ctx: MessageBuildingContext,
        val nodes: List<OutgoingSegment.Forward.Node>,
        private val nestedForwardCollector: NestedForwardCollector,
    ) {
        private val nodeSemaphore = Semaphore(4)
        private val commonMsgList = mutableListOf<suspend () -> CommonMessage>()

        private fun addAsync(elem: suspend () -> CommonMessage) {
            commonMsgList += elem
        }

        private fun OutgoingSegment.Forward.Node.build() = addAsync {
            nodeSemaphore.withPermit {
                val subCtx = MessageBuildingContext(
                    client = ctx.client,
                    scene = ctx.scene,
                    peerUin = ctx.peerUin,
                    peerUid = ctx.peerUid,
                    segments = segments,
                    nestedForwardCollector = nestedForwardCollector,
                    uploadSemaphore = ctx.uploadSemaphore,
                    onProgress = ctx.onProgress,
                    forwardAvatarCache = ctx.forwardAvatarCache,
                    forwardSourceGroupUin = sourceGroupUin,
                )
                val subElems = subCtx.build()
                val nodeSequence = sequence?.takeIf { it > 0L } ?: Random.nextInt(1000000, 9999999).toLong()
                val explicitAvatarUrl = avatarUrl?.takeIf { it.isNotEmpty() }
                val fromUid = when {
                    !senderUid.isNullOrEmpty() -> senderUid
                    explicitAvatarUrl != null -> ""
                    senderUin == ctx.client.uin && ctx.client.session.uid.isNotEmpty() -> ctx.client.uid
                    senderUin > 0L -> try {
                        ctx.client.config.identityResolver.resolveUid(
                            uin = senderUin,
                            groupHint = sourceGroupUin
                                ?: if (ctx.scene == MessageScene.GROUP) ctx.peerUin else null,
                        ).orEmpty()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        ""
                    }

                    else -> ""
                }
                val forwardExt = when {
                    explicitAvatarUrl != null -> ContentHead.Forward(
                        field3 = 2,
                        avatar = explicitAvatarUrl,
                    )

                    fromUid.isNotEmpty() -> ContentHead.Forward()

                    senderUin > 0L -> {
                        val obfuscatedAvatar = ctx.forwardAvatarCache.getOrResolve(ctx.client, senderUin)
                        if (obfuscatedAvatar.isNotEmpty()) {
                            ContentHead.Forward(
                                field3 = 2,
                                avatar = obfuscatedAvatar,
                            )
                        } else {
                            ContentHead.Forward()
                        }
                    }

                    else -> ContentHead.Forward()
                }
                CommonMessage(
                    routingHead = RoutingHead(
                        fromUin = 0L,
                        fromUid = fromUid,
                        toUid = if (ctx.scene == MessageScene.FRIEND) ctx.client.uid else "",
                        commonC2C = if (ctx.scene == MessageScene.FRIEND) {
                            RoutingHead.CommonC2C(name = senderName)
                        } else {
                            null
                        },
                        group = if (ctx.scene == MessageScene.GROUP) {
                            RoutingHead.CommonGroup(
                                groupCode = ctx.peerUin,
                                groupCard = senderName,
                                groupCardType = 2,
                            )
                        } else {
                            null
                        },
                    ),
                    contentHead = ContentHead(
                        type = when (ctx.scene) {
                            MessageScene.FRIEND -> 166
                            MessageScene.GROUP -> 82
                            MessageScene.TEMP -> 141
                        },
                        random = Random.nextInt(1, Int.MAX_VALUE),
                        sequence = nodeSequence,
                        time = timestamp,
                        pkgNum = 1,
                        clientSequence = nodeSequence,
                        msgUid = Random.nextLong(1000000000000, 9999999999999),
                        forwardExt = forwardExt,
                    ),
                    messageBody = MessageBody(
                        richText = RichText(elems = subElems),
                    ),
                )
            }
        }

        suspend fun build(): List<CommonMessage> {
            nodes.forEach { it.build() }
            return coroutineScope {
                commonMsgList.map { async { it() } }.awaitAll()
            }
        }
    }
}
