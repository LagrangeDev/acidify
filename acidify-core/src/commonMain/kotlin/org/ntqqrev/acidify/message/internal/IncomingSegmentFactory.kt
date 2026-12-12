package org.ntqqrev.acidify.message.internal

import dev.karmakrafts.kompress.Inflater
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.*
import org.ntqqrev.acidify.internal.json.message.ForwardJsonPayload
import org.ntqqrev.acidify.internal.json.message.ForwardXmlPayload
import org.ntqqrev.acidify.internal.json.message.lightAppJsonModule
import org.ntqqrev.acidify.internal.proto.message.CommonMessage
import org.ntqqrev.acidify.internal.proto.message.Elem
import org.ntqqrev.acidify.internal.proto.message.elem.SourceMsg
import org.ntqqrev.acidify.internal.proto.message.extra.*
import org.ntqqrev.acidify.internal.proto.message.media.MsgInfo
import org.ntqqrev.acidify.internal.service.message.RecvLongMsg
import org.ntqqrev.acidify.internal.util.BinaryReader
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.message.BotIncomingSegment
import org.ntqqrev.acidify.message.ImageSubType
import org.ntqqrev.acidify.message.MessageScene
import kotlin.io.encoding.Base64

internal interface IncomingSegmentFactory<T : BotIncomingSegment> {
    fun tryParse(ctx: MessageParsingContext): T?

    companion object {
        val factories = listOf(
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

    object Text : IncomingSegmentFactory<BotIncomingSegment> {
        override fun tryParse(ctx: MessageParsingContext): BotIncomingSegment? {
            if (ctx.hasMarkdown) return null
            val text = ctx.tryPeekType { text } ?: return null
            ctx.consume()

            if (text.pbReserve.isNotEmpty()) {
                val attr = runCatching { text.pbReserve.pbDecode<TextResvAttr>() }.getOrNull()
                if (attr != null) {
                    if (ctx.scene != MessageScene.GROUP || text.attr6Buf.isNotEmpty()) {
                        when (attr.atType) {
                            1 -> return BotIncomingSegment.Mention(
                                // Mention all
                                uin = null,
                                uid = null,
                                name = text.textMsg,
                            )

                            2 -> return BotIncomingSegment.Mention(
                                // specific user
                                uin = attr.atMemberUin,
                                uid = attr.atMemberUid,
                                name = text.textMsg,
                            )
                        }
                    }

                    attr.urlRichInfo?.let { info ->
                        return BotIncomingSegment.Text(
                            text = text.textMsg,
                            urlRichInfo = BotIncomingSegment.Text.UrlRichInfo(
                                title = info.title,
                                desc = info.desc,
                                icon = info.icon,
                                isDefaultPicture = info.isDefaultPicture,
                            ),
                        )
                    }
                }
            }

            return BotIncomingSegment.Text(
                text = text.textMsg,
            )
        }
    }

    object Face : IncomingSegmentFactory<BotIncomingSegment.Face> {
        override fun tryParse(ctx: MessageParsingContext): BotIncomingSegment.Face? {
            ctx.tryPeekType { face }?.let { face ->
                ctx.consume()
                val detail = ctx.bot.faceDetailMap[face.index.toString()]
                return BotIncomingSegment.Face(
                    faceId = face.index,
                    summary = "[${detail?.qDes?.removePrefix("/") ?: "表情"}]",
                    isLarge = false,
                )
            }

            ctx.tryPeekType { commonElem }?.let { common ->
                val serviceType = common.serviceType
                if (serviceType == 33) {
                    ctx.consume()
                    val extra = common.pbElem.pbDecode<QSmallFaceExtra>()
                    val faceId = extra.faceId
                    val detail = ctx.bot.faceDetailMap[faceId.toString()]
                    return BotIncomingSegment.Face(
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
                    val detail = ctx.bot.faceDetailMap[faceId.toString()]
                    ctx.tryPeekType { text }?.let { ctx.skip() }
                    return BotIncomingSegment.Face(
                        faceId = faceId,
                        summary = "[${
                            (detail?.qDes ?: extra.preview.takeIf { it.isNotEmpty() })
                                ?.removePrefix("/")
                                ?: "超级表情"
                        }]",
                        isLarge = true,
                    )
                }
            }
            return null
        }
    }

    object Reply : IncomingSegmentFactory<BotIncomingSegment.Reply> {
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

        private fun ByteArray.attr6BufMentionUin(): Long? {
            if (size < 11 || this[6].toInt() != 0) return null
            return ((this[7].toLong() and 0xFF) shl 24) or
                    ((this[8].toLong() and 0xFF) shl 16) or
                    ((this[9].toLong() and 0xFF) shl 8) or
                    (this[10].toLong() and 0xFF)
        }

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
         * 计算 `srcMsg` 之后紧随的协议伴生元素数量（纯元信息 elem，以及群聊回复自动附带的 `@被回复者` 与单个分隔空格），
         * 按语义逐项匹配而非按固定数量截断，以兼容省略部分伴生元素的非标准实现。
         * 供入站解析与构造外发 `SourceMsg` 剥离嵌套引用时共用同一套判定规则。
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

        override fun tryParse(ctx: MessageParsingContext): BotIncomingSegment.Reply? {
            val reply = ctx.tryPeekType { srcMsg }
                ?: return null
            ctx.consume()
            val skipCount = companionElemCount(ctx.elems, ctx.currentIndex, ctx.scene, reply)
            if (skipCount > 0) {
                ctx.skip(skipCount)
            }
            return BotIncomingSegment.Reply(
                sequence = when (ctx.scene) {
                    MessageScene.GROUP -> reply.origSeqs.firstOrNull() ?: 0L
                    else -> if (reply.pbReserve.isNotEmpty()) {
                        reply.pbReserve.pbDecode<SourceMsg.PbReserve>().friendSequence
                    } else {
                        0L
                    }
                },
                senderUin = reply.senderUin,
                senderName = reply.srcMsg?.let {
                    val commonMsg = it.pbDecode<CommonMessage>()
                    commonMsg.routingHead.group?.groupCard
                },
                timestamp = reply.time,
                segments = ctx.bot.buildSegments(
                    elems = reply.elems,
                    scene = ctx.scene,
                ),
            )
        }
    }

    object Image : IncomingSegmentFactory<BotIncomingSegment.Image> {
        override fun tryParse(ctx: MessageParsingContext): BotIncomingSegment.Image? {
            val common = ctx.tryPeekType { commonElem } ?: return null
            val businessType = common.businessType
            if (businessType != 10 && businessType != 20) return null
            ctx.consume()
            val msgInfo = common.pbElem.pbDecode<MsgInfo>()
            val index = msgInfo.msgInfoBody.firstOrNull()?.index ?: return null
            val info = index.info
            val picBiz = msgInfo.extBizInfo.pic
            return BotIncomingSegment.Image(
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
    }

    object Record : IncomingSegmentFactory<BotIncomingSegment.Record> {
        override fun tryParse(ctx: MessageParsingContext): BotIncomingSegment.Record? {
            val common = ctx.tryPeekType { commonElem } ?: return null
            val businessType = common.businessType
            if (businessType != 12 && businessType != 22) return null
            ctx.consume()
            val msgInfo = common.pbElem.pbDecode<MsgInfo>()
            val index = msgInfo.msgInfoBody.firstOrNull()?.index ?: return null
            val info = index.info
            return BotIncomingSegment.Record(
                fileId = index.fileUuid,
                duration = info.time,
            )
        }
    }

    object Video : IncomingSegmentFactory<BotIncomingSegment.Video> {
        override fun tryParse(ctx: MessageParsingContext): BotIncomingSegment.Video? {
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
            return BotIncomingSegment.Video(
                fileId = videoIndex.fileUuid,
                duration = videoInfo.time,
                width = videoInfo.width,
                height = videoInfo.height,
                thumbFileId = thumbIndex?.fileUuid?.takeIf { it.isNotEmpty() },
            )
        }
    }

    object File : IncomingSegmentFactory<BotIncomingSegment.File> {
        /**
         * 从 `TransElem(24).elemValue` 的 TLV 流（`uint8 tag` + `uint16_be length` + `value`）中提取 `tag == 1` 的 ObjMsg 负载，
         * 对应 NTQQ `FileMsgCodec::ParseTransElem`。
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
         * 解析 `GroupFileExtra.Inner.Info.extInfoJson` 中嵌套的新版合并转发扩展：
         * `JSON["ExtInfo"]` -> Base64 解码 -> `MultiForwardFileExtraWrapper` -> `fileExt`（field 2）。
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

        override fun tryParse(ctx: MessageParsingContext): BotIncomingSegment.File? {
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
                fileHash = multiForwardExt.fileSubId.takeIf { it.isNotEmpty() }
            } else {
                fileId = info.fileId
                fileName = fallbackName
                fileSize = info.fileSize
                fileHash = null
            }
            if (fileId.isEmpty() && fileName.isEmpty()) return null

            ctx.consume()
            return BotIncomingSegment.File(
                fileId = fileId,
                fileName = fileName,
                fileSize = fileSize,
                fileHash = fileHash,
            )
        }
    }

    object Forward : IncomingSegmentFactory<BotIncomingSegment.Forward> {
        /**
         * 解析最终暴露给调用方的 `resId`：
         * - 若卡片本身自带非空 `rawResId`，直接沿用；
         * - 若为嵌套合并转发（`rawResId` 为空，没有独立的远程 resId），
         *   则从候选 `fileName`（JSON 的 `extra.filename` / `meta.detail.uniseq`，或 XML 的 `m_fileName`）
         *   中匹配当前 `PbMultiMsgTransmit.items` 里的条目，并编码为 `"<outerResId>:<fileName>"`，
         *   供后续 `getForwardedMessages` 无状态定位到对应的内层 item。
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

        /**
         * 从 `ForwardJsonPayload.extra` 提取 `filename` 字段。
         * QQ 协议中 `extra` 通常是转义后的 JSON 字符串（如 `"{\"filename\":\"...\",\"tsum\":2}\n"`），
         * 也兼容部分客户端直接传 JSON 对象的情况。
         */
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

        override fun tryParse(ctx: MessageParsingContext): BotIncomingSegment.Forward? {
            ctx.tryPeekType { richMsg }?.let { forward ->
                if (forward.serviceId != 0 && forward.serviceId != 35) return null
                val bytesTemplate1 = forward.bytesTemplate1
                if (bytesTemplate1.isEmpty()) return null
                val xml = when (bytesTemplate1[0].toInt()) {
                    0 -> bytesTemplate1.decodeToString(startIndex = 1)
                    1 -> runCatching {
                        Inflater.inflate(
                            bytesTemplate1.sliceArray(1 until bytesTemplate1.size),
                            raw = false
                        ).decodeToString()
                    }.getOrNull() ?: return null

                    else -> return null
                }
                val body = runCatching {
                    ForwardXmlPayload.xmlModule.decodeFromString<ForwardXmlPayload>(xml)
                }.getOrNull() ?: return null
                if (body.serviceId.isNotEmpty() && body.serviceId != "35") return null
                ctx.consume()

                val titles = body.items.flatMap { it.titles }.map { it.text }
                val summaries = body.items.flatMap { it.summaries }.map { it.text }
                val rawResId = body.resId.ifEmpty { forward.bytesMsgResid.decodeToString() }
                return BotIncomingSegment.Forward(
                    resId = resolveForwardResId(ctx, rawResId, body.fileName),
                    title = titles.firstOrNull().orEmpty(),
                    preview = titles.drop(1),
                    summary = summaries.firstOrNull().orEmpty(),
                )
            }

            ctx.tryPeekType { lightAppElem }?.let { elem ->
                val compressed = elem.bytesData
                val json = Inflater.inflate(
                    compressed.sliceArray(1 until compressed.size),
                    raw = false
                ).decodeToString()
                val appName = Json.parseToJsonElement(json)
                    .jsonObject["app"]
                    ?.jsonPrimitive
                    ?.content
                    ?: return null
                if (appName != "com.tencent.multimsg") return null
                ctx.consume()

                val forwardPayload = lightAppJsonModule.decodeFromString<ForwardJsonPayload>(json)
                val detail = forwardPayload.meta.detail
                val extraFileName = extractExtraFileName(forwardPayload)
                return BotIncomingSegment.Forward(
                    resId = resolveForwardResId(ctx, detail.resid, extraFileName, detail.uniseq),
                    title = detail.source,
                    preview = detail.news.map { it.text },
                    summary = detail.summary,
                )
            }

            return null
        }
    }

    object MarketFace : IncomingSegmentFactory<BotIncomingSegment.MarketFace> {
        override fun tryParse(ctx: MessageParsingContext): BotIncomingSegment.MarketFace? {
            val market = ctx.tryPeekType { marketFace } ?: return null
            ctx.consume()
            if (ctx.tryPeekType { text }?.textMsg == market.summary) {
                ctx.skip()
            }
            val faceIdHex = market.faceId.toHexString()
            return BotIncomingSegment.MarketFace(
                url = "https://gxh.vip.qq.com/club/item/parcel/item/${faceIdHex.take(2)}/$faceIdHex/raw300.gif",
                summary = market.summary,
                emojiId = faceIdHex,
                emojiPackageId = market.tabId,
                key = market.key,
            )
        }
    }

    object LightApp : IncomingSegmentFactory<BotIncomingSegment.LightApp> {
        override fun tryParse(ctx: MessageParsingContext): BotIncomingSegment.LightApp? {
            val elem = ctx.tryPeekType { lightAppElem } ?: return null
            ctx.consume()
            if (ctx.tryPeekType { text } != null) {
                ctx.skip()
            }
            val compressed = elem.bytesData
            val json = Inflater.inflate(
                compressed.sliceArray(1 until compressed.size),
                raw = false
            ).decodeToString()
            val appName = Json.parseToJsonElement(json)
                .jsonObject["app"]
                ?.jsonPrimitive
                ?.content
                ?: return null
            return BotIncomingSegment.LightApp(
                appName = appName,
                jsonPayload = json,
            )
        }
    }

    object Markdown : IncomingSegmentFactory<BotIncomingSegment.Markdown> {
        override fun tryParse(ctx: MessageParsingContext): BotIncomingSegment.Markdown? {
            val elem = ctx.tryPeekType { commonElem } ?: return null
            if (!(elem.serviceType == 45 && elem.businessType == 1 && elem.pbElem.isNotEmpty())) return null
            ctx.consume()
            val markdown = elem.pbElem.pbDecode<MarkdownExtra>()
            return BotIncomingSegment.Markdown(
                content = markdown.content
            )
        }
    }
}
