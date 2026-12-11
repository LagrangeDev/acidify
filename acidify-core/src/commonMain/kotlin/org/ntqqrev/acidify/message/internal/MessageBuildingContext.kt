package org.ntqqrev.acidify.message.internal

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
import org.ntqqrev.acidify.AbstractBot
import org.ntqqrev.acidify.getFaceDetail
import org.ntqqrev.acidify.getFriendHistoryMessages
import org.ntqqrev.acidify.getGroupHistoryMessages
import org.ntqqrev.acidify.getUidByUin
import org.ntqqrev.acidify.resolveObfuscatedAvatarUrl
import org.ntqqrev.acidify.internal.json.message.ForwardJsonPayload
import org.ntqqrev.acidify.internal.json.message.lightAppJsonModule
import org.ntqqrev.acidify.internal.proto.message.*
import org.ntqqrev.acidify.internal.proto.message.elem.*
import org.ntqqrev.acidify.internal.proto.message.extra.QBigFaceExtra
import org.ntqqrev.acidify.internal.proto.message.extra.QSmallFaceExtra
import org.ntqqrev.acidify.internal.proto.message.extra.SourceMsgResvAttr
import org.ntqqrev.acidify.internal.proto.message.extra.TextResvAttr
import org.ntqqrev.acidify.internal.service.message.RichMediaUpload
import org.ntqqrev.acidify.internal.service.message.SendLongMsg
import org.ntqqrev.acidify.internal.util.MediaSourceMetadata
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.message.BotOutgoingSegment
import org.ntqqrev.acidify.message.MessageScene
import kotlin.random.Random

internal class MessageBuildingContext(
    val bot: AbstractBot,
    val scene: MessageScene,
    val peerUin: Long,
    val peerUid: String,
    val segments: List<BotOutgoingSegment>,
    private val nestedForwardCollector: NestedForwardCollector? = null,
    private val uploadSemaphore: Semaphore = Semaphore(4),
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

    private val logger = bot.createLogger(this)

    // Deferred until build() so that the work is bound to the caller's coroutine.
    private val elemsList = mutableListOf<suspend () -> List<Elem>>()

    private fun addAsync(elem: suspend () -> Elem) {
        elemsList.add { listOf(elem()) }
    }

    private fun addMultipleAsync(elems: suspend () -> List<Elem>) {
        elemsList.add(elems)
    }

    fun BotOutgoingSegment.Text.build() = addAsync {
        Elem(text = Text(textMsg = text))
    }

    fun BotOutgoingSegment.Mention.build() = addAsync {
        val displayName = if (name.startsWith("@")) name else "@$name"
        if (nestedForwardCollector != null) {
            return@addAsync Elem(text = Text(textMsg = displayName))
        }
        val memberUid = if (uin != null) {
            bot.getUidByUin(
                uin = uin,
                mayComeFromGroupUin = if (scene == MessageScene.GROUP) peerUin else null,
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
                ).pbEncode()
            )
        )
    }

    fun BotOutgoingSegment.Face.build() = addAsync {
        val needsFaceDetail = (isLarge && (faceId == 5 || faceId >= 260)) || faceId >= 260
        val faceDetail = bot.faceDetailMap[faceId.toString()]
            ?: if (needsFaceDetail) {
                try {
                    bot.getFaceDetail(faceId.toString())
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
                    throw IllegalArgumentException("要发送的表情 ID 不存在: $faceId")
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
                    throw IllegalArgumentException("要发送的表情 ID 不存在: $faceId")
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

    fun BotOutgoingSegment.Reply.build() = addMultipleAsync {
        if (nestedForwardCollector != null) {
            logger.w { "合并转发内不支持引用原消息序列号，已忽略 Reply(seq=$sequence)" }
            return@addMultipleAsync emptyList()
        }
        val replied = when (scene) {
            MessageScene.FRIEND -> bot::getFriendHistoryMessages
            MessageScene.GROUP -> bot::getGroupHistoryMessages
            else -> throw IllegalArgumentException("不支持的消息场景: $scene")
        }(peerUin, 1, sequence).messages.firstOrNull()

        if (replied == null) {
            logger.w { "无法引用消息: 找不到对应的消息 (seq=$sequence)" }
            return@addMultipleAsync emptyList()
        }

        val rawElems = replied.raw.messageBody.richText.elems
        val quotedElems = buildList(rawElems.size) {
            var index = 0
            while (index < rawElems.size) {
                val elem = rawElems[index]
                val srcMsg = elem.srcMsg
                if (srcMsg != null) {
                    // 同步剥离原消息引用及其紧随的协议伴生元素（如群聊回复自动附带的 @ 与空格），
                    // 避免连续回复导致引用链逐轮增长或在引用预览中多出重复 @
                    index += 1 + IncomingSegmentFactory.Reply.companionElemCount(rawElems, index + 1, scene, srcMsg)
                    continue
                }
                if (elem.commonElem?.serviceType == 38) {
                    // 不嵌入原消息的表情回应统计等无关元数据
                    index++
                    continue
                }
                add(elem)
                index++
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
                    senderUid = replied.senderUid,
                ).pbEncode(),
            )
        )

        // 群消息需要额外添加 @ 提及（客户端会根据 uid 显示昵称）
        if (scene == MessageScene.GROUP) {
            listOf(
                srcMsgElem,
                Elem(
                    text = Text(
                        textMsg = "@${replied.senderUin}",
                        pbReserve = TextResvAttr(
                            atType = 2,
                            atMemberUin = replied.senderUin,
                            atMemberUid = replied.senderUid,
                        ).pbEncode()
                    )
                ),
                Elem(text = Text(textMsg = " "))
            )
        } else {
            listOf(srcMsgElem)
        }
    }

    fun BotOutgoingSegment.Image.build() = addMultipleAsync {
        uploadSemaphore.withPermit {
            val metadata = MediaSourceMetadata.from(raw)
            val imageMd5 = metadata.md5.toHexString()
            val imageSha1 = metadata.sha1.toHexString()

            val uploadResp = when (scene) {
                MessageScene.FRIEND -> {
                    bot.client.callService(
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
                            textSummary = summary
                        )
                    )
                }

                MessageScene.GROUP -> {
                    bot.client.callService(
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
                            groupUin = peerUin
                        )
                    )
                }

                else -> throw IllegalArgumentException("不支持的消息场景: $scene")
            }

            if (uploadResp.uKey.isNotEmpty()) {
                bot.client.highwayContext.uploadImage(
                    imageSource = raw,
                    imageSize = metadata.size,
                    imageMd5 = metadata.md5,
                    imageSha1 = metadata.sha1,
                    uploadResp = uploadResp,
                    messageScene = scene
                )
            } else {
                logger.d { "uKey 为空，服务器可能已存在该图片，跳过上传" }
            }

            val msgInfoBuf = uploadResp.msgInfoBuf
            val businessType = when (scene) {
                MessageScene.FRIEND -> 10
                MessageScene.GROUP -> 20
                MessageScene.TEMP -> throw IllegalArgumentException("不支持的消息场景: $scene")
            }

            buildList {
                when (scene) {
                    MessageScene.FRIEND -> add(
                        Elem(
                            notOnlineImage = uploadResp.compatQMsg
                        )
                    )

                    MessageScene.GROUP -> add(
                        Elem(
                            customFace = uploadResp.compatQMsg
                        )
                    )

                    MessageScene.TEMP -> {}
                }

                add(
                    Elem(
                        commonElem = CommonElem(
                            serviceType = 48,
                            pbElem = msgInfoBuf,
                            businessType = businessType,
                        )
                    )
                )
            }
        }
    }

    fun BotOutgoingSegment.Record.build() = addAsync {
        uploadSemaphore.withPermit {
            val metadata = MediaSourceMetadata.from(rawSilk)
            val recordMd5 = metadata.md5.toHexString()
            val recordSha1 = metadata.sha1.toHexString()

            val uploadResp = when (scene) {
                MessageScene.FRIEND -> {
                    bot.client.callService(
                        RichMediaUpload.PrivateRecord,
                        RichMediaUpload.RecordUploadRequest(
                            audioSize = metadata.size,
                            audioMd5 = recordMd5,
                            audioSha1 = recordSha1,
                            audioDuration = duration.toInt()
                        )
                    )
                }

                MessageScene.GROUP -> {
                    bot.client.callService(
                        RichMediaUpload.GroupRecord,
                        RichMediaUpload.RecordUploadRequest(
                            audioSize = metadata.size,
                            audioMd5 = recordMd5,
                            audioSha1 = recordSha1,
                            audioDuration = duration.toInt(),
                            groupUin = peerUin
                        )
                    )
                }

                else -> throw IllegalArgumentException("不支持的消息场景: $scene")
            }

            if (uploadResp.uKey.isNotEmpty()) {
                bot.client.highwayContext.uploadRecord(
                    recordSource = rawSilk,
                    recordSize = metadata.size,
                    recordMd5 = metadata.md5,
                    recordSha1 = metadata.sha1,
                    uploadResp = uploadResp,
                    messageScene = scene
                )
            } else {
                logger.d { "uKey 为空，服务器可能已存在该语音，跳过上传" }
            }

            val msgInfoBuf = uploadResp.msgInfoBuf
            val businessType = when (scene) {
                MessageScene.FRIEND -> 12
                MessageScene.GROUP -> 22
                MessageScene.TEMP -> throw IllegalArgumentException("不支持的消息场景: $scene")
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

    fun BotOutgoingSegment.Video.build() = addAsync {
        uploadSemaphore.withPermit {
            val videoMetadata = MediaSourceMetadata.from(raw)
            val thumbMetadata = MediaSourceMetadata.from(thumb)
            val videoMd5 = videoMetadata.md5.toHexString()
            val videoSha1 = videoMetadata.sha1.toHexString()

            val thumbMd5 = thumbMetadata.md5.toHexString()
            val thumbSha1 = thumbMetadata.sha1.toHexString()

            val uploadResp = when (scene) {
                MessageScene.FRIEND -> {
                    bot.client.callService(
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
                            thumbnailPicFormat = thumbFormat.underlying
                        )
                    )
                }

                MessageScene.GROUP -> {
                    bot.client.callService(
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
                            groupUin = peerUin
                        )
                    )
                }

                else -> throw IllegalArgumentException("不支持的消息场景: $scene")
            }

            if (uploadResp.uKey.isNotEmpty()) {
                // TODO: fix highway here
                val success = bot.client.flashTransferContext.uploadFile(
                    uKey = uploadResp.uKey,
                    appId = if (scene == MessageScene.FRIEND) 1413 else 1415,
                    source = raw,
                    size = videoMetadata.size,
                    onProgress = onProgress,
                )
                if (!success) {
                    throw IllegalStateException("视频文件上传失败")
                }
            } else {
                logger.d { "uKey 为空，服务器可能已存在该视频，跳过上传" }
                onProgress?.invoke(videoMetadata.size, videoMetadata.size)
            }

            if (uploadResp.subFileInfos.firstOrNull()?.uKey?.isNotEmpty() == true) {
                bot.client.highwayContext.uploadVideoThumbnail(
                    thumbnailSource = thumb,
                    thumbnailSize = thumbMetadata.size,
                    thumbnailMd5 = thumbMetadata.md5,
                    thumbnailSha1 = thumbMetadata.sha1,
                    uploadResp = uploadResp,
                    messageScene = scene
                )
            } else {
                logger.d { "视频缩略图 uKey 为空，服务器可能已存在该缩略图，跳过上传" }
            }

            val msgInfoBuf = uploadResp.msgInfoBuf
            val businessType = when (scene) {
                MessageScene.FRIEND -> 11
                MessageScene.GROUP -> 21
                MessageScene.TEMP -> throw IllegalArgumentException("不支持的消息场景: $scene")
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

    fun BotOutgoingSegment.Forward.build() = addAsync {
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

        // 遵循新版 NTQQ 合并转发协议：整棵转发树打平存入同一份 PbMultiMsgTransmit.items，
        // 仅最外层调用一次 SsoSendLongMsg 获取根 resId；内层转发卡片 resid 留空，通过 filename 同包索引。
        val resId = if (isRootForward) {
            bot.client.callService(
                SendLongMsg,
                SendLongMsg.Req(
                    scene = scene,
                    peerUin = peerUin,
                    peerUid = peerUid,
                    messages = commonMessages,
                    nestedForwardTrace = collector.snapshot(),
                )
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
            view = "contact"
        )
        val str = lightAppJsonModule.encodeToString(lightApp)
        val buffer = Buffer()
        buffer.writeByte(0x01)
        buffer.write(Deflater.deflate(str.encodeToByteArray(), raw = false))

        Elem(
            lightAppElem = LightAppElem(
                bytesData = buffer.readByteArray()
            )
        )
    }

    fun BotOutgoingSegment.MarketFace.build() = addAsync {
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

    fun BotOutgoingSegment.LightApp.build() = addAsync {
        val buffer = Buffer()
        buffer.writeByte(0x01)
        buffer.write(Deflater.deflate(jsonPayload.encodeToByteArray(), raw = false))
        Elem(
            lightAppElem = LightAppElem(
                bytesData = buffer.readByteArray()
            )
        )
    }

    suspend fun build(): List<Elem> {
        segments.forEach {
            when (it) {
                is BotOutgoingSegment.Text -> it.build()
                is BotOutgoingSegment.Mention -> it.build()
                is BotOutgoingSegment.Face -> it.build()
                is BotOutgoingSegment.Reply -> it.build()
                is BotOutgoingSegment.Image -> it.build()
                is BotOutgoingSegment.Record -> it.build()
                is BotOutgoingSegment.Video -> it.build()
                is BotOutgoingSegment.Forward -> it.build()
                is BotOutgoingSegment.MarketFace -> it.build()
                is BotOutgoingSegment.LightApp -> it.build()
            }
        }
        return coroutineScope {
            elemsList.map { async { it() } }.awaitAll().flatten()
        }
    }

    internal class Forward(
        val ctx: MessageBuildingContext,
        val nodes: List<BotOutgoingSegment.Forward.Node>,
        private val nestedForwardCollector: NestedForwardCollector,
    ) {
        private val nodeSemaphore = Semaphore(4)
        private val commonMsgList = mutableListOf<suspend () -> CommonMessage>()

        private fun addAsync(elem: suspend () -> CommonMessage) {
            commonMsgList.add(elem)
        }

        fun BotOutgoingSegment.Forward.Node.build() = addAsync {
            nodeSemaphore.withPermit {
                val subCtx = MessageBuildingContext(
                    bot = ctx.bot,
                    scene = ctx.scene,
                    peerUin = ctx.peerUin,
                    peerUid = ctx.peerUid,
                    segments = segments,
                    nestedForwardCollector = nestedForwardCollector,
                    uploadSemaphore = ctx.uploadSemaphore,
                )
                val subElems = subCtx.build()
                val fakeSequence = Random.nextInt(1000000, 9999999).toLong()
                val explicitAvatarUrl = avatarUrl?.takeIf { it.isNotEmpty() }
                val fromUid = when {
                    !senderUid.isNullOrEmpty() -> senderUid
                    explicitAvatarUrl != null -> ""
                    senderUin > 0L -> try {
                        ctx.bot.getUidByUin(
                            uin = senderUin,
                            mayComeFromGroupUin = sourceGroupUin
                                ?: if (ctx.scene == MessageScene.GROUP) ctx.peerUin else null,
                        )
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
                        val obfuscatedAvatar = ctx.bot.resolveObfuscatedAvatarUrl(senderUin)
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
                        toUid = if (ctx.scene == MessageScene.FRIEND) ctx.bot.uid else "",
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
                        }
                    ),
                    contentHead = ContentHead(
                        type = when (ctx.scene) {
                            MessageScene.FRIEND -> 166
                            MessageScene.GROUP -> 82
                            MessageScene.TEMP -> 141
                        },
                        random = Random.nextInt(1, Int.MAX_VALUE),
                        sequence = fakeSequence,
                        time = timestamp,
                        pkgNum = 1,
                        clientSequence = fakeSequence,
                        msgUid = Random.nextLong(1000000000000, 9999999999999),
                        forwardExt = forwardExt,
                    ),
                    messageBody = MessageBody(
                        richText = RichText(elems = subElems)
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
