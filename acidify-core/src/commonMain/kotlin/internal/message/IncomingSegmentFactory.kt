package org.ntqqrev.acidify.internal.message

import dev.karmakrafts.kompress.Inflater
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.*
import nl.adaptivity.xmlutil.ExperimentalXmlUtilApi
import nl.adaptivity.xmlutil.serialization.XML
import org.ntqqrev.acidify.internal.json.message.ForwardJsonPayload
import org.ntqqrev.acidify.internal.json.message.ForwardXmlPayload
import org.ntqqrev.acidify.internal.proto.message.CommonMessage
import org.ntqqrev.acidify.internal.proto.message.Elem
import org.ntqqrev.acidify.internal.proto.message.elem.CustomFace
import org.ntqqrev.acidify.internal.proto.message.elem.NotOnlineImage
import org.ntqqrev.acidify.internal.proto.message.elem.SourceMsg
import org.ntqqrev.acidify.internal.proto.message.extra.*
import org.ntqqrev.acidify.internal.proto.message.media.MsgInfo
import org.ntqqrev.acidify.internal.service.message.GroupPicDown
import org.ntqqrev.acidify.internal.service.message.OffPicDown
import org.ntqqrev.acidify.internal.service.message.RecvLongMsg
import org.ntqqrev.acidify.internal.util.BinaryReader
import org.ntqqrev.acidify.internal.util.decodeFileIdOrNull
import org.ntqqrev.acidify.internal.util.decodePttWaveformOrEmpty
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.model.message.ImageSubType
import org.ntqqrev.acidify.model.message.IncomingSegment
import org.ntqqrev.acidify.model.message.MessageScene
import kotlin.io.encoding.Base64

internal val lightAppJsonModule: Json = Json {
    encodeDefaults = true
    ignoreUnknownKeys = true
}

@OptIn(ExperimentalXmlUtilApi::class)
private val forwardXmlModule: XML = XML.v1 {
    policy {
        unknownChildHandler = { _, _, _, _, _ -> emptyList() }
    }
}

internal fun ByteArray.attr6BufMentionUin(): Long? {
    if (size < 11 || this[6].toInt() != 0) return null
    return ((this[7].toLong() and 0xFF) shl 24) or
            ((this[8].toLong() and 0xFF) shl 16) or
            ((this[9].toLong() and 0xFF) shl 8) or
            (this[10].toLong() and 0xFF)
}

internal fun decompressLightAppPayload(bytes: ByteArray): String? {
    if (bytes.isEmpty()) return null
    return when (bytes[0].toInt()) {
        0 -> bytes.decodeToString(startIndex = 1)
        1 -> runCatching {
            Inflater.inflate(
                bytes.sliceArray(1 until bytes.size),
                raw = false,
            ).decodeToString()
        }.getOrNull()

        else -> null
    }
}

internal interface IncomingSegmentFactory<T : IncomingSegment> {
    suspend fun tryParse(ctx: MessageParsingContext): T?

    companion object {
        val factories: List<IncomingSegmentFactory<*>> = listOf(
            Text,
            Face,
            Reply,
            Image,
            Record,
            Video,
            File,
            Forward,
            MarketFace,
            LightApp,
            Markdown,
        )
    }

    object Text : IncomingSegmentFactory<IncomingSegment> {
        override suspend fun tryParse(ctx: MessageParsingContext): IncomingSegment? {
            if (ctx.hasMarkdown) return null
            val text = ctx.tryPeekType { text } ?: return null
            ctx.consume()

            if (text.pbReserve.isNotEmpty()) {
                val attr = runCatching { text.pbReserve.pbDecode<TextResvAttr>() }.getOrNull()
                if (attr != null) {
                    if (ctx.scene == MessageScene.GROUP && text.attr6Buf.isNotEmpty()) {
                        when (attr.atType) {
                            1 -> return IncomingSegment.Mention(
                                uin = null,
                                uid = null,
                                name = text.textMsg,
                            )

                            2 -> {
                                var mentionUin = attr.atMemberUin.takeIf { it > 0L }
                                    ?: text.attr6Buf.attr6BufMentionUin()
                                    ?: 0L
                                val mentionUid = attr.atMemberUid
                                if (mentionUin > 0L && mentionUid.isNotEmpty()) {
                                    ctx.client.config.identityResolver.record(mentionUin, mentionUid)
                                } else if (mentionUin == 0L && mentionUid.isNotEmpty()) {
                                    mentionUin = ctx.client.config.identityResolver.resolveUin(mentionUid) ?: 0L
                                }
                                return IncomingSegment.Mention(
                                    uin = mentionUin,
                                    uid = mentionUid,
                                    name = text.textMsg,
                                )
                            }
                        }
                    }

                    attr.urlRichInfo?.let { info ->
                        return IncomingSegment.Text(
                            text = text.textMsg,
                            urlRichInfo = IncomingSegment.Text.UrlRichInfo(
                                title = info.title,
                                desc = info.desc,
                                icon = info.icon,
                                isDefaultPicture = info.isDefaultPicture,
                            ),
                        )
                    }
                }
            }

            return IncomingSegment.Text(
                text = text.textMsg,
            )
        }
    }

    object Face : IncomingSegmentFactory<IncomingSegment.Face> {
        override suspend fun tryParse(ctx: MessageParsingContext): IncomingSegment.Face? {
            ctx.tryPeekType { face }?.let { face ->
                ctx.consume()
                val detail = ctx.getFaceDetail(face.index)
                return IncomingSegment.Face(
                    faceId = face.index,
                    summary = "[${detail?.qDes?.removePrefix("/") ?: "表情"}]",
                    isLarge = false,
                )
            }

            val common = ctx.tryPeekType { commonElem } ?: return null
            val serviceType = common.serviceType
            if (serviceType == 33) {
                ctx.consume()
                val extra = common.pbElem.pbDecode<QSmallFaceExtra>()
                val faceId = extra.faceId
                val detail = ctx.getFaceDetail(faceId)
                return IncomingSegment.Face(
                    faceId = faceId,
                    summary = "[${
                        (detail?.qDes ?: extra.text.takeIf { it.isNotEmpty() })
                            ?.removePrefix("/")
                            ?: "表情"
                    }]",
                    isLarge = false,
                )
            }

            if (serviceType == 37) {
                ctx.consume()
                val extra = common.pbElem.pbDecode<QBigFaceExtra>()
                val faceId = extra.faceId
                val detail = ctx.getFaceDetail(faceId)
                if (ctx.tryPeekType { text } != null) {
                    ctx.skip()
                }
                return IncomingSegment.Face(
                    faceId = faceId,
                    summary = "[${
                        (detail?.qDes ?: extra.preview.takeIf { it.isNotEmpty() })
                            ?.removePrefix("/")
                            ?: "超级表情"
                    }]",
                    isLarge = true,
                )
            }
            return null
        }
    }

    object Reply : IncomingSegmentFactory<IncomingSegment.Reply> {
        private fun Elem.isNonContent(): Boolean =
            text == null &&
                    face == null &&
                    notOnlineImage == null &&
                    transElemInfo == null &&
                    marketFace == null &&
                    customFace == null &&
                    richMsg == null &&
                    videoFile == null &&
                    srcMsg == null &&
                    lightAppElem == null &&
                    commonElem == null

        private fun Elem.isCompanionMention(replySenderUin: Long, replySenderUid: String): Boolean {
            val text = this.text ?: return false
            if (text.pbReserve.isNotEmpty()) {
                val attr = runCatching { text.pbReserve.pbDecode<TextResvAttr>() }.getOrNull()
                    ?: return false
                if (attr.atType != 2) return false
                val matchesUin = replySenderUin != 0L && attr.atMemberUin == replySenderUin
                val matchesUid = replySenderUid.isNotEmpty() && attr.atMemberUid == replySenderUid
                if (matchesUin || matchesUid) return true
                if (attr.atMemberUin == 0L && attr.atMemberUid.isEmpty() && replySenderUin != 0L) {
                    return text.attr6Buf.attr6BufMentionUin() == replySenderUin
                }
                return false
            }
            return replySenderUin != 0L && text.attr6Buf.attr6BufMentionUin() == replySenderUin
        }

        private fun Elem.isSeparatorSpace(): Boolean {
            val text = this.text ?: return false
            return text.pbReserve.isEmpty() && text.attr6Buf.isEmpty() && text.textMsg == " "
        }

        /**
         * Counts the protocol companion elements immediately following `srcMsg`
         * (non-content metadata elements, plus the auto-inserted `@target` mention and space in group replies),
         * matching semantically rather than by fixed count so non-standard implementations are tolerated.
         * Shared by incoming parsing and outgoing `SourceMsg` nested-quote stripping.
         */
        fun companionElemCount(
            elems: List<Elem>,
            startIndex: Int,
            scene: MessageScene,
            reply: SourceMsg,
        ): Int {
            var index = startIndex
            while (index < elems.size && elems[index].isNonContent()) {
                index++
            }
            if (scene == MessageScene.GROUP && index < elems.size) {
                val replySenderUid = reply.pbReserve.takeIf { it.isNotEmpty() }
                    ?.let { runCatching { it.pbDecode<SourceMsg.PbReserve>().senderUid }.getOrNull() }
                    .orEmpty()
                if (elems[index].isCompanionMention(reply.senderUin, replySenderUid)) {
                    index++
                    if (index < elems.size && elems[index].isSeparatorSpace()) {
                        index++
                    }
                }
            }
            return index - startIndex
        }

        override suspend fun tryParse(ctx: MessageParsingContext): IncomingSegment.Reply? {
            val reply = ctx.tryPeekType { srcMsg } ?: return null
            ctx.consume()
            val skipCount = companionElemCount(ctx.elems, ctx.currentIndex, ctx.scene, reply)
            if (skipCount > 0) {
                ctx.skip(skipCount)
            }
            val pbReserve = reply.pbReserve.takeIf { it.isNotEmpty() }
                ?.let { runCatching { it.pbDecode<SourceMsg.PbReserve>() }.getOrNull() }
            if (pbReserve != null) {
                if (reply.senderUin > 0L && pbReserve.senderUid.isNotEmpty()) {
                    ctx.client.config.identityResolver.record(reply.senderUin, pbReserve.senderUid)
                }
                if (reply.toUin > 0L && pbReserve.receiverUid.isNotEmpty()) {
                    ctx.client.config.identityResolver.record(reply.toUin, pbReserve.receiverUid)
                }
            }
            val senderUin = reply.senderUin.takeIf { it > 0L }
                ?: pbReserve?.senderUid?.takeIf { it.isNotEmpty() }
                    ?.let { ctx.client.config.identityResolver.resolveUin(it) }
                ?: 0L
            return IncomingSegment.Reply(
                sequence = when (ctx.scene) {
                    MessageScene.GROUP -> reply.origSeqs.firstOrNull() ?: 0L
                    else -> pbReserve?.friendSequence ?: 0L
                },
                senderUin = senderUin,
                senderName = reply.srcMsg?.let {
                    val head = runCatching { it.pbDecode<CommonMessage>() }.getOrNull()?.routingHead
                    head?.group?.groupCard?.takeIf { name -> name.isNotEmpty() }
                        ?: head?.commonC2C?.name?.takeIf { name -> name.isNotEmpty() }
                },
                timestamp = reply.time,
                segments = buildSegments(
                    client = ctx.client,
                    elems = reply.elems,
                    scene = ctx.scene,
                    peerUin = ctx.peerUin,
                    peerUid = ctx.peerUid,
                ),
            )
        }
    }

    object Image : IncomingSegmentFactory<IncomingSegment.Image> {
        private fun isNtv2ImageFileUuid(candidate: String): Boolean {
            if (candidate.isEmpty() || '/' in candidate || ':' in candidate) return false
            val decoded = decodeFileIdOrNull(candidate) ?: return false
            return decoded.appId == 1406 || decoded.appId == 1407
        }

        private fun extractQueryParam(url: String, key: String): String? {
            val queryStart = url.indexOf('?')
            if (queryStart < 0 || queryStart == url.lastIndex) return null
            val query = url.substring(queryStart + 1)
            for (pair in query.split('&')) {
                val eq = pair.indexOf('=')
                if (eq > 0 && pair.substring(0, eq).equals(key, ignoreCase = true)) {
                    return pair.substring(eq + 1).takeIf { it.isNotEmpty() }
                }
            }
            return null
        }

        private fun resolveDirectUrlOrNtv2Uuid(
            urls: List<String>,
            defaultDomain: String,
            candidateResId: String? = null,
        ): String? {
            for (rawUrl in urls) {
                if (rawUrl.isEmpty()) continue
                val fileIdParam = extractQueryParam(rawUrl, "fileid")
                val hasRKey = extractQueryParam(rawUrl, "rkey") != null
                if (!hasRKey && fileIdParam != null && isNtv2ImageFileUuid(fileIdParam)) {
                    return fileIdParam
                }
            }
            if (candidateResId != null && isNtv2ImageFileUuid(candidateResId)) {
                return candidateResId
            }
            for (rawUrl in urls) {
                if (rawUrl.isEmpty()) continue
                if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
                    return rawUrl
                }
                if (rawUrl.startsWith("/download?") || rawUrl.startsWith("download?")) {
                    continue
                }
                val path = if (rawUrl.startsWith("/")) rawUrl else "/$rawUrl"
                return "https://$defaultDomain$path"
            }
            return null
        }

        private fun parseNotOnlineImage(
            ctx: MessageParsingContext,
            img: NotOnlineImage,
            isFlash: Boolean = false,
        ): IncomingSegment.Image? {
            val reserve = img.pbReserve
            val resIdStr = img.resId.decodeToString()
            val downloadPathStr = img.downloadPath.decodeToString()
            val fileId = resolveDirectUrlOrNtv2Uuid(
                urls = listOf(img.origUrl, img.bigUrl, img.thumbUrl, img.url400),
                defaultDomain = OffPicDown.DEFAULT_DOMAIN,
                candidateResId = resIdStr,
            ) ?: run {
                val resKey = when {
                    img.fileId != 0L -> img.fileId.toString()
                    resIdStr.isNotEmpty() -> resIdStr
                    else -> downloadPathStr
                }
                if (resKey.isEmpty()) return null
                OffPicDown.encodeResourceId(ctx.peerUid.orEmpty(), resKey)
            }
            val defaultSummary = if (isFlash) "[闪照]" else "[图片]"
            return IncomingSegment.Image(
                fileId = fileId,
                width = img.picWidth,
                height = img.picHeight,
                subType = when (reserve?.subType ?: 0) {
                    0 -> ImageSubType.NORMAL
                    else -> ImageSubType.STICKER
                },
                summary = reserve?.summary?.ifEmpty { defaultSummary } ?: defaultSummary,
            )
        }

        private fun parseCustomFace(
            ctx: MessageParsingContext,
            face: CustomFace,
            isFlash: Boolean = false,
        ): IncomingSegment.Image? {
            val reserve = face.pbReserve
            val fileId = resolveDirectUrlOrNtv2Uuid(
                urls = listOf(face.origUrl, face.bigUrl, face.thumbUrl, face.x400Url),
                defaultDomain = GroupPicDown.DEFAULT_DOMAIN,
            ) ?: run {
                val md5Hex = face.md5.toHexString()
                when {
                    ctx.peerUin > 0L && (face.fileId != 0L || face.md5.isNotEmpty()) ->
                        GroupPicDown.encodeResourceId(ctx.peerUin, face.fileId, md5Hex)

                    face.md5.size == 16 ->
                        "https://${GroupPicDown.DEFAULT_DOMAIN}/gchatpic_new/0/0-0-${md5Hex.uppercase()}/0"

                    else -> return null
                }
            }
            val defaultSummary = if (isFlash) "[闪照]" else "[图片]"
            return IncomingSegment.Image(
                fileId = fileId,
                width = face.width,
                height = face.height,
                subType = when (reserve?.subType ?: 0) {
                    0 -> ImageSubType.NORMAL
                    else -> ImageSubType.STICKER
                },
                summary = reserve?.summary?.ifEmpty { defaultSummary } ?: defaultSummary,
            )
        }

        override suspend fun tryParse(ctx: MessageParsingContext): IncomingSegment.Image? {
            ctx.tryPeekType { commonElem }?.let { common ->
                if (common.serviceType == 48 &&
                    (common.businessType == 10 || common.businessType == 20) &&
                    common.pbElem.isNotEmpty()
                ) {
                    ctx.consume()
                    val msgInfo = common.pbElem.pbDecode<MsgInfo>()
                    val index = msgInfo.msgInfoBody.firstOrNull()?.index ?: return null
                    val info = index.info
                    val picBiz = msgInfo.extBizInfo.pic
                    return IncomingSegment.Image(
                        fileId = index.fileUuid,
                        width = info.width,
                        height = info.height,
                        subType = when (picBiz.bizType) {
                            0 -> ImageSubType.NORMAL
                            else -> ImageSubType.STICKER
                        },
                        summary = picBiz.textSummary.ifEmpty { "[图片]" },
                    )
                }

                if (common.serviceType == 3 && common.pbElem.isNotEmpty()) {
                    val flashExtra = runCatching { common.pbElem.pbDecode<FlashPicExtra>() }.getOrNull()
                        ?: return null
                    val parsed = flashExtra.flashC2cPic
                        ?.let { parseNotOnlineImage(ctx, it, isFlash = true) }
                        ?: flashExtra.flashTroopPic
                            ?.let { parseCustomFace(ctx, it, isFlash = true) }
                        ?: return null
                    ctx.consume()
                    if (ctx.tryPeekType { text }?.textMsg?.contains("闪照") == true) {
                        ctx.skip()
                    }
                    return parsed
                }
            }

            if (!ctx.hasNtv2Image) {
                ctx.tryPeekType { notOnlineImage }?.takeIf { it.isNotEmpty() }?.let { bytes ->
                    val parsed = parseNotOnlineImage(ctx, bytes.pbDecode())
                    if (parsed != null) {
                        ctx.consume()
                        return parsed
                    }
                }

                ctx.tryPeekType { customFace }?.takeIf { it.isNotEmpty() }?.let { bytes ->
                    val parsed = parseCustomFace(ctx, bytes.pbDecode())
                    if (parsed != null) {
                        ctx.consume()
                        return parsed
                    }
                }
            }

            return null
        }
    }

    object Record : IncomingSegmentFactory<IncomingSegment.Record> {
        override suspend fun tryParse(ctx: MessageParsingContext): IncomingSegment.Record? {
            val common = ctx.tryPeekType { commonElem } ?: return null
            val businessType = common.businessType
            if (businessType != 12 && businessType != 22) return null
            ctx.consume()
            val msgInfo = common.pbElem.pbDecode<MsgInfo>()
            val index = msgInfo.msgInfoBody.firstOrNull()?.index ?: return null
            val info = index.info
            val waveform = decodePttWaveformOrEmpty(msgInfo.extBizInfo.ptt.waveform)
                .ifEmpty {
                    ctx.generalFlags?.pbReserve?.pttWaveform
                        ?.let(::decodePttWaveformOrEmpty)
                        .orEmpty()
                }
            return IncomingSegment.Record(
                fileId = index.fileUuid,
                duration = info.time,
                waveform = waveform,
            ).apply { fileInfo = info }
        }
    }

    object Video : IncomingSegmentFactory<IncomingSegment.Video> {
        override suspend fun tryParse(ctx: MessageParsingContext): IncomingSegment.Video? {
            val common = ctx.tryPeekType { commonElem } ?: return null
            val businessType = common.businessType
            if (businessType != 11 && businessType != 21) return null
            ctx.consume()
            val msgInfo = common.pbElem.pbDecode<MsgInfo>()
            val videoIndex = (msgInfo.msgInfoBody.firstOrNull { it.index.subType == 0 }
                ?: msgInfo.msgInfoBody.firstOrNull())?.index ?: return null
            val thumbIndex = (msgInfo.msgInfoBody.firstOrNull { it.index.subType == 100 }
                ?: msgInfo.msgInfoBody.firstOrNull { it.index.subType != 0 })?.index
            val videoInfo = videoIndex.info
            return IncomingSegment.Video(
                fileId = videoIndex.fileUuid,
                duration = videoInfo.time,
                width = videoInfo.width,
                height = videoInfo.height,
                thumbFileId = thumbIndex?.fileUuid?.takeIf { it.isNotEmpty() },
            )
        }
    }

    object File : IncomingSegmentFactory<IncomingSegment.File> {
        /**
         * Extracts the `tag == 1` ObjMsg payload from the TLV stream
         * (`uint8 tag` + `uint16_be length` + `value`) in `TransElem(24).elemValue`,
         * corresponding to NTQQ `FileMsgCodec::ParseTransElem`.
         */
        private fun extractObjMsgPayload(raw: ByteArray): ByteArray? {
            val reader = BinaryReader(raw)
            while (reader.remaining >= 3) {
                val tag = reader.readUByte().toInt()
                val length = reader.readUShort().toInt()
                if (length > reader.remaining) return null
                if (tag == 1) {
                    return reader.readBytes(length)
                }
                reader.skip(length)
            }
            return null
        }

        /**
         * Parses nested multi-forward extension metadata inside `GroupFileExtra.Inner.Info.extInfoJson`:
         * `JSON["ExtInfo"]` -> Base64 decode -> `MultiForwardFileExtraWrapper` -> `fileExt` (field 2).
         */
        private fun parseMultiForwardFileExt(extInfoJson: String): MultiForwardFileExt? {
            if (extInfoJson.isBlank()) return null
            val jsonObj = runCatching { Json.parseToJsonElement(extInfoJson) as? JsonObject }.getOrNull()
                ?: return null
            val extInfoBase64 = (jsonObj["ExtInfo"] as? JsonPrimitive)
                ?.takeIf { it.isString }
                ?.content
                ?.filterNot { it.isWhitespace() }
                ?.takeIf { it.isNotEmpty() }
                ?: return null
            val normalizedBase64 = extInfoBase64
                .replace('-', '+')
                .replace('_', '/')
                .let { s ->
                    val rem = s.length % 4
                    if (rem == 0) s else s.padEnd(s.length + (4 - rem), '=')
                }
            val pbBytes = runCatching { Base64.decode(normalizedBase64) }.getOrNull() ?: return null
            return runCatching { pbBytes.pbDecode<MultiForwardFileExtraWrapper>() }
                .getOrNull()
                ?.fileExt
        }

        override suspend fun tryParse(ctx: MessageParsingContext): IncomingSegment.File? {
            val trans = ctx.tryPeekType { transElemInfo } ?: return null
            if (trans.elemType != 24) return null
            val data = extractObjMsgPayload(trans.elemValue) ?: return null
            val extra = runCatching { data.pbDecode<GroupFileExtra>() }.getOrNull() ?: return null
            if (extra.msgType != 0 && extra.msgType != 6) return null
            val info = extra.inner.firstOrNull()?.info ?: return null

            val multiForwardExt = parseMultiForwardFileExt(info.extInfoJson)
            val fallbackName = info.fileName.ifEmpty { extra.fileName }
            val fileId: String
            val fileName: String
            val fileSize: Long
            val fileHash: String?
            if (multiForwardExt != null) {
                fileId = multiForwardExt.fileUuid.ifEmpty { info.fileId }
                fileName = multiForwardExt.fileName.ifEmpty { fallbackName }
                fileSize = multiForwardExt.fileSize.takeIf { it > 0L } ?: info.fileSize
                fileHash = multiForwardExt.fileIdCrc.takeIf { it.isNotEmpty() }
            } else {
                fileId = info.fileId
                fileName = fallbackName
                fileSize = info.fileSize
                fileHash = null
            }
            if (fileId.isEmpty() && fileName.isEmpty()) return null

            ctx.consume()
            return IncomingSegment.File(
                fileId = fileId,
                fileName = fileName,
                fileSize = fileSize,
                fileHash = fileHash,
            )
        }
    }

    object Forward : IncomingSegmentFactory<IncomingSegment.Forward> {
        /**
         * Resolves the `resId` exposed to callers:
         * - If the card carries a non-empty `rawResId`, use it directly.
         * - For nested forwards (`rawResId` is empty), match candidate `fileName` values against
         *   `PbMultiMsgTransmit.items` and encode `"<outerResId>:<fileName>"` for stateless lookup.
         */
        private fun resolveForwardResId(
            ctx: MessageParsingContext,
            rawResId: String,
            vararg candidateFileNames: String?,
        ): String {
            if (rawResId.isNotEmpty()) return rawResId
            val outerResId = ctx.forwardOuterResId ?: return rawResId
            val matchedFileName = candidateFileNames
                .firstOrNull { !it.isNullOrEmpty() && it in ctx.forwardAvailableFileNames }
                ?: return rawResId
            return RecvLongMsg.encodeNestedResId(outerResId, matchedFileName)
        }

        private fun extractExtraFileName(payload: ForwardJsonPayload): String? {
            val extraObj = when (val extra = payload.extra) {
                is JsonObject -> extra
                is JsonPrimitive -> if (extra.isString && extra.content.isNotBlank()) {
                    runCatching { Json.parseToJsonElement(extra.content) as? JsonObject }.getOrNull()
                } else {
                    null
                }

                else -> null
            }
            return (extraObj?.get("filename") as? JsonPrimitive)?.content?.takeIf { it.isNotEmpty() }
        }

        override suspend fun tryParse(ctx: MessageParsingContext): IncomingSegment.Forward? {
            ctx.tryPeekType { richMsg }?.let { forward ->
                if (forward.serviceId != 0 && forward.serviceId != 35) return null
                val bytesTemplate1 = forward.bytesTemplate1
                if (bytesTemplate1.isEmpty()) return null
                val xml = decompressLightAppPayload(bytesTemplate1) ?: return null
                val body = runCatching {
                    forwardXmlModule.decodeFromString<ForwardXmlPayload>(xml)
                }.getOrNull() ?: return null
                if (body.serviceId.isNotEmpty() && body.serviceId != "35") return null
                ctx.consume()

                val titles = body.items.flatMap { it.titles }.map { it.text }
                val summaries = body.items.flatMap { it.summaries }.map { it.text }
                val rawResId = body.resId
                    .ifEmpty { forward.bytesMsgResid.decodeToString().trim() }
                    .ifEmpty { if (ctx.forwardOuterResId == null) ctx.longTextResId else "" }
                return IncomingSegment.Forward(
                    resId = resolveForwardResId(ctx, rawResId, body.fileName),
                    title = titles.firstOrNull().orEmpty(),
                    preview = titles.drop(1),
                    summary = summaries.firstOrNull().orEmpty(),
                )
            }

            ctx.tryPeekType { lightAppElem }?.let { elem ->
                val json = decompressLightAppPayload(elem.bytesData) ?: return null
                val appName = runCatching {
                    Json.parseToJsonElement(json)
                        .jsonObject["app"]
                        ?.jsonPrimitive
                        ?.content
                }.getOrNull() ?: return null
                if (appName != "com.tencent.multimsg") return null
                ctx.consume()

                val forwardPayload = lightAppJsonModule.decodeFromString<ForwardJsonPayload>(json)
                val detail = forwardPayload.meta.detail
                val extraFileName = extractExtraFileName(forwardPayload)
                val rawResId = detail.resid
                    .ifEmpty { elem.bytesMsgResid.decodeToString().trim() }
                    .ifEmpty { if (ctx.forwardOuterResId == null) ctx.longTextResId else "" }
                return IncomingSegment.Forward(
                    resId = resolveForwardResId(ctx, rawResId, extraFileName, detail.uniseq),
                    title = detail.source,
                    preview = detail.news.map { it.text },
                    summary = detail.summary,
                )
            }

            return null
        }
    }

    object MarketFace : IncomingSegmentFactory<IncomingSegment.MarketFace> {
        override suspend fun tryParse(ctx: MessageParsingContext): IncomingSegment.MarketFace? {
            val market = ctx.tryPeekType { marketFace } ?: return null
            ctx.consume()
            if (ctx.tryPeekType { text }?.textMsg == market.summary) {
                ctx.skip()
            }
            val faceIdHex = market.faceId.toHexString()
            return IncomingSegment.MarketFace(
                url = "https://gxh.vip.qq.com/club/item/parcel/item/${faceIdHex.take(2)}/$faceIdHex/raw300.gif",
                summary = market.summary,
                emojiId = faceIdHex,
                emojiPackageId = market.tabId,
                key = market.key,
            )
        }
    }

    object LightApp : IncomingSegmentFactory<IncomingSegment.LightApp> {
        override suspend fun tryParse(ctx: MessageParsingContext): IncomingSegment.LightApp? {
            val elem = ctx.tryPeekType { lightAppElem } ?: return null
            ctx.consume()
            if (ctx.tryPeekType { text } != null) {
                ctx.skip()
            }
            val json = decompressLightAppPayload(elem.bytesData) ?: return null
            val appName = runCatching {
                Json.parseToJsonElement(json)
                    .jsonObject["app"]
                    ?.jsonPrimitive
                    ?.content
            }.getOrNull() ?: return null
            return IncomingSegment.LightApp(
                appName = appName,
                jsonPayload = json,
            )
        }
    }

    object Markdown : IncomingSegmentFactory<IncomingSegment.Markdown> {
        override suspend fun tryParse(ctx: MessageParsingContext): IncomingSegment.Markdown? {
            val elem = ctx.tryPeekType { commonElem } ?: return null
            if (!(elem.serviceType == 45 && elem.businessType == 1 && elem.pbElem.isNotEmpty())) return null
            ctx.consume()
            val markdown = elem.pbElem.pbDecode<MarkdownExtra>()
            return IncomingSegment.Markdown(
                content = markdown.content,
            )
        }
    }
}
