package org.ntqqrev.acidify.milky.transform

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.ntqqrev.acidify.milky.ImageInfo
import org.ntqqrev.acidify.milky.MediaSourceScope
import org.ntqqrev.acidify.milky.MilkyContext
import org.ntqqrev.acidify.milky.tracked
import org.ntqqrev.acidify.model.message.ImageFormat
import org.ntqqrev.acidify.model.message.ImageSubType
import org.ntqqrev.acidify.model.message.MessageScene
import org.ntqqrev.acidify.spi.MediaSource.Companion.toMediaSource
import org.ntqqrev.milky.*
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import org.ntqqrev.acidify.model.message.EssenceMessage as BotEssenceMessage
import org.ntqqrev.acidify.model.message.EssenceSegment as BotEssenceSegment
import org.ntqqrev.acidify.model.message.ForwardedMessage as BotForwardedMessage
import org.ntqqrev.acidify.model.message.IncomingMessage as BotIncomingMessage
import org.ntqqrev.acidify.model.message.IncomingSegment as BotIncomingSegment
import org.ntqqrev.acidify.model.message.OutgoingSegment as BotOutgoingSegment

internal suspend fun MilkyContext.transformIncomingMessage(msg: BotIncomingMessage): IncomingMessage? {
    return when (msg.scene) {
        MessageScene.FRIEND -> {
            val friend = bot.getFriend(msg.peerUin) ?: return null
            IncomingMessage.Friend(
                peerId = msg.peerUin,
                messageSeq = msg.sequence,
                senderId = msg.senderUin,
                time = msg.timestamp,
                segments = coroutineScope {
                    msg.segments.map {
                        async { transformIncomingSegment(it) }
                    }.awaitAll()
                },
                friend = friend.toMilkyEntity(),
            )
        }

        MessageScene.GROUP -> {
            val group = bot.getGroup(msg.peerUin) ?: return null
            val member = group.getMember(msg.senderUin) ?: return null
            IncomingMessage.Group(
                peerId = msg.peerUin,
                messageSeq = msg.sequence,
                senderId = msg.senderUin,
                time = msg.timestamp,
                segments = coroutineScope {
                    msg.segments.map {
                        async { transformIncomingSegment(it) }
                    }.awaitAll()
                },
                group = group.toMilkyEntity(),
                groupMember = member.toMilkyEntity(),
                reactions = msg.reactions.map { reaction ->
                    GroupMessageReaction(
                        faceId = reaction.faceId,
                        reactionType = reaction.type.toMilkyReactionType(),
                        count = reaction.count,
                        isSelfReacted = reaction.isAdded,
                    )
                },
            )
        }

        else -> null
    }
}

internal suspend fun MilkyContext.transformForwardedMessage(msg: BotForwardedMessage): IncomingForwardedMessage {
    return IncomingForwardedMessage(
        messageSeq = msg.sequence,
        senderName = msg.senderName,
        avatarUrl = msg.avatarUrl,
        time = msg.timestamp,
        segments = coroutineScope {
            msg.segments.map { segment ->
                async { transformIncomingSegment(segment) }
            }.awaitAll()
        },
    )
}

internal suspend fun MilkyContext.transformIncomingSegment(segment: BotIncomingSegment): IncomingSegment {
    return when (segment) {
        is BotIncomingSegment.Text -> IncomingSegment.Text(
            data = IncomingSegment.Text.Data(
                text = segment.text,
            ),
        )

        is BotIncomingSegment.Mention -> if (segment.uin != null || segment.uid != null) {
            IncomingSegment.Mention(
                data = IncomingSegment.Mention.Data(
                    userId = segment.uin?.takeIf { it > 0L }
                        ?: segment.uid?.takeIf { it.isNotEmpty() }?.let { bot.getUinByUid(it) }
                        ?: 0L,
                    name = segment.name.removePrefix("@"),
                ),
            )
        } else {
            IncomingSegment.MentionAll(
                data = IncomingSegment.MentionAll.Data(),
            )
        }

        is BotIncomingSegment.Face -> IncomingSegment.Face(
            data = IncomingSegment.Face.Data(
                faceId = segment.faceId.toString(),
                isLarge = segment.isLarge,
            ),
        )

        is BotIncomingSegment.Reply -> IncomingSegment.Reply(
            data = IncomingSegment.Reply.Data(
                messageSeq = segment.sequence,
                senderId = segment.senderUin,
                senderName = segment.senderName,
                time = segment.timestamp,
                segments = coroutineScope {
                    segment.segments.map {
                        async { transformIncomingSegment(it) }
                    }.awaitAll()
                },
            ),
        )

        is BotIncomingSegment.Image -> IncomingSegment.Image(
            data = IncomingSegment.Image.Data(
                resourceId = segment.fileId,
                tempUrl = bot.client.media.getDownloadUrl(segment.fileId),
                width = segment.width,
                height = segment.height,
                subType = segment.subType.toMilkyString(),
                summary = segment.summary,
            ),
        )

        is BotIncomingSegment.Record -> IncomingSegment.Record(
            data = IncomingSegment.Record.Data(
                resourceId = segment.fileId,
                tempUrl = bot.client.media.getDownloadUrl(segment.fileId),
                duration = segment.duration,
            ),
        )

        is BotIncomingSegment.Video -> IncomingSegment.Video(
            data = IncomingSegment.Video.Data(
                resourceId = segment.fileId,
                tempUrl = bot.client.media.getDownloadUrl(segment.fileId),
                duration = segment.duration,
                width = segment.width,
                height = segment.height,
            ),
        )

        is BotIncomingSegment.File -> IncomingSegment.File(
            data = IncomingSegment.File.Data(
                fileId = segment.fileId,
                fileName = segment.fileName,
                fileSize = segment.fileSize,
                fileHash = segment.fileHash,
            ),
        )

        is BotIncomingSegment.Forward -> IncomingSegment.Forward(
            data = IncomingSegment.Forward.Data(
                forwardId = segment.resId,
                title = segment.title,
                preview = segment.preview,
                summary = segment.summary,
            ),
        )

        is BotIncomingSegment.MarketFace -> IncomingSegment.MarketFace(
            data = IncomingSegment.MarketFace.Data(
                emojiPackageId = segment.emojiPackageId,
                emojiId = segment.emojiId,
                key = segment.key,
                summary = segment.summary,
                url = segment.url,
            ),
        )

        is BotIncomingSegment.LightApp -> IncomingSegment.LightApp(
            data = IncomingSegment.LightApp.Data(
                appName = segment.appName,
                jsonPayload = segment.jsonPayload,
            ),
        )

        is BotIncomingSegment.Markdown -> IncomingSegment.Markdown(
            data = IncomingSegment.Markdown.Data(
                content = segment.content,
            ),
        )
    }
}

context(scope: MediaSourceScope)
internal suspend fun MilkyContext.transformOutgoingSegment(
    scene: MessageScene,
    peerUin: Long,
    segment: OutgoingSegment,
): BotOutgoingSegment {
    val logger = bot.client.createLogger("MessageTransform")
    return when (segment) {
        is OutgoingSegment.Text -> BotOutgoingSegment.Text(
            text = segment.data.text,
        )

        is OutgoingSegment.Mention -> {
            if (scene == MessageScene.FRIEND) {
                // Private chats do not support mentions; fall back to plain text.
                BotOutgoingSegment.Text("@${segment.data.userId} ")
            } else {
                val group = bot.getGroup(peerUin)
                val member = group?.getMember(segment.data.userId)
                BotOutgoingSegment.Mention(
                    uin = segment.data.userId,
                    name = member?.card?.takeIf { it.isNotEmpty() }
                        ?: member?.nickname
                        ?: segment.data.userId.toString(),
                )
            }
        }

        is OutgoingSegment.MentionAll -> if (scene == MessageScene.FRIEND) {
            // Private chats do not support mention-all; fall back to plain text.
            BotOutgoingSegment.Text("@全体成员 ")
        } else {
            BotOutgoingSegment.Mention(
                uin = null,
                name = "全体成员",
            )
        }

        is OutgoingSegment.Face -> BotOutgoingSegment.Face(
            faceId = segment.data.faceId.toInt(),
            isLarge = false,
        )

        is OutgoingSegment.Reply -> BotOutgoingSegment.Reply(
            sequence = segment.data.messageSeq,
        )

        is OutgoingSegment.Image -> {
            val imageData = resolveUri(segment.data.uri).readByteArrayAsync()
            val imageInfo = codec.getImageInfo(imageData)
            BotOutgoingSegment.Image(
                raw = imageData,
                format = imageInfo.format,
                width = imageInfo.width,
                height = imageInfo.height,
                subType = segment.data.subType.toImageSubType(),
                summary = segment.data.summary ?: "[图片]",
            )
        }

        is OutgoingSegment.Record -> {
            val audioData = resolveUri(segment.data.uri).readByteArrayAsync()
            val silkDuration = audioData.getSilkDurationOrNull()
            if (silkDuration != null) {
                logger.d { "语音 ${segment.data.uri} 已是 Silk 格式，跳过编码" }
                return BotOutgoingSegment.Record(
                    rawSilk = audioData,
                    duration = silkDuration.inWholeSeconds,
                )
            }
            // Attempt PCM conversion; if it fails, assume input is already raw PCM.
            val pcmData = try {
                codec.audioToPcm(audioData)
            } catch (e: Exception) {
                if (e is CancellationException) {
                    currentCoroutineContext().ensureActive()
                }
                logger.w(e) { "语音 ${segment.data.uri} 转 PCM 失败，尝试直接编码" }
                audioData
            }
            val silkData = codec.silkEncode(pcmData)
            val duration = codec.calculatePcmDuration(pcmData)
            val waveform = pcmData.calculatePcmWaveform()
            logger.d { "语音 ${segment.data.uri} 编码完成，时长 ${duration.inWholeSeconds} 秒" }
            BotOutgoingSegment.Record(
                rawSilk = silkData,
                duration = duration.inWholeSeconds,
                waveform = waveform,
            )
        }

        is OutgoingSegment.Video -> {
            val videoSource = resolveUri(segment.data.uri)
            val videoInfo = codec.getVideoInfo(videoSource)
            logger.d { "视频 ${segment.data.uri} 信息：${videoInfo.width}x${videoInfo.height}，时长 ${videoInfo.duration.inWholeSeconds} 秒" }
            val thumbSource = if (segment.data.thumbUri != null) {
                resolveUri(segment.data.thumbUri)
            } else {
                tracked {
                    codec.getVideoFirstFrameJpg(videoSource).toMediaSource()
                }
            }
            val thumbInfo = codec.getImageInfo(thumbSource.readByteArrayAsync())
            BotOutgoingSegment.Video(
                raw = videoSource,
                width = videoInfo.width,
                height = videoInfo.height,
                duration = videoInfo.duration.inWholeSeconds,
                thumb = thumbSource,
                thumbFormat = thumbInfo.format,
            )
        }

        is OutgoingSegment.Forward -> {
            val nodes = segment.data.messages.map { msg ->
                BotOutgoingSegment.Forward.Node(
                    senderUin = msg.userId,
                    senderName = msg.senderName,
                    segments = coroutineScope {
                        msg.segments.map { seg ->
                            async { transformOutgoingSegment(scene, peerUin, seg) }
                        }.awaitAll()
                    },
                    timestamp = msg.time ?: Clock.System.now().epochSeconds,
                )
            }
            BotOutgoingSegment.Forward(
                nodes = nodes,
                title = segment.data.title ?: "群聊的聊天记录",
                preview = segment.data.preview ?: nodes.take(4).map {
                    it.senderName + ": " + it.segments.joinToString("")
                },
                summary = segment.data.summary ?: "查看${segment.data.messages.size}条转发消息",
                prompt = segment.data.prompt ?: "[聊天记录]",
            )
        }

        is OutgoingSegment.MarketFace -> BotOutgoingSegment.MarketFace(
            emojiId = segment.data.emojiId,
            emojiPackageId = segment.data.emojiPackageId,
            key = segment.data.key,
            summary = segment.data.summary ?: "[商城表情]",
        )

        is OutgoingSegment.LightApp -> BotOutgoingSegment.LightApp(
            jsonPayload = segment.data.jsonPayload,
        )
    }
}

private fun ByteArray.getSilkDurationOrNull(): Duration? {
    val frameStart = when {
        matchesSilkHeader(0) -> SILK_HEADER.size
        firstOrNull() == 0x02.toByte() && matchesSilkHeader(1) -> SILK_HEADER.size + 1
        else -> return null
    }

    var offset = frameStart
    var frameCount = 0
    while (offset + 2 <= size) {
        val frameSize = (this[offset].toInt() and 0xff) or
            ((this[offset + 1].toInt() and 0xff) shl 8)
        if (frameSize == 0xffff || offset + 2 + frameSize > size) break
        frameCount++
        offset += 2 + frameSize
    }
    return (frameCount * SILK_FRAME_DURATION_MS).milliseconds
}

private fun ByteArray.matchesSilkHeader(offset: Int): Boolean {
    if (size - offset < SILK_HEADER.size) return false
    return SILK_HEADER.indices.all { this[offset + it] == SILK_HEADER[it] }
}

private val SILK_HEADER = "#!SILK_V3".encodeToByteArray()
private const val SILK_FRAME_DURATION_MS = 20
private const val PCM_WAVEFORM_SAMPLE_COUNT = 50
private const val PCM_WAVEFORM_MIN_REFERENCE = 4096.0
private const val PCM_WAVEFORM_TARGET_PEAK = 135.0

/**
 * Computes QQ voice waveform amplitudes (`0..255`) from 16-bit signed little-endian mono PCM.
 *
 * Uses [PCM_WAVEFORM_SAMPLE_COUNT] buckets (matching QQ desktop's `DEFAULT_WAVELINE_MAX = 50` so
 * clients never under-fill the bar count) and scales peak RMS to [PCM_WAVEFORM_TARGET_PEAK] (`135`,
 * mapping to ~89.8% under QQ's cubic ease-out curve `1 - (1 - v/255)^3`, just below the `>0.9`
 * synthetic sine-jitter threshold).
 */
internal fun ByteArray.calculatePcmWaveform(sampleCount: Int = PCM_WAVEFORM_SAMPLE_COUNT): List<Int>? {
    val totalSamples = size / 2
    if (totalSamples <= 0 || sampleCount <= 0) return null
    val bucketCount = minOf(sampleCount, totalSamples)
    val rmsValues = DoubleArray(bucketCount)
    var maxRms = 0.0
    for (bucket in 0 until bucketCount) {
        val start = (bucket.toLong() * totalSamples / bucketCount).toInt()
        val end = ((bucket + 1L) * totalSamples / bucketCount).toInt().coerceAtLeast(start + 1)
        var sumSquares = 0.0
        for (i in start until end) {
            val byteIndex = i * 2
            val sample = (this[byteIndex].toInt() and 0xFF) or (this[byteIndex + 1].toInt() shl 8)
            val value = sample.toDouble()
            sumSquares += value * value
        }
        val rms = sqrt(sumSquares / (end - start))
        rmsValues[bucket] = rms
        if (rms > maxRms) maxRms = rms
    }
    val reference = max(maxRms, PCM_WAVEFORM_MIN_REFERENCE)
    return List(bucketCount) { i ->
        (rmsValues[i] / reference * PCM_WAVEFORM_TARGET_PEAK).roundToInt().coerceIn(0, 255)
    }
}

context(scope: MediaSourceScope)
internal suspend fun MilkyContext.transformEssenceMessage(msg: BotEssenceMessage): GroupEssenceMessage {
    return GroupEssenceMessage(
        groupId = msg.groupUin,
        messageSeq = msg.messageSeq,
        messageTime = msg.messageTime,
        senderId = msg.senderUin,
        senderName = msg.senderName,
        operatorId = msg.operatorUin,
        operatorName = msg.operatorName,
        operationTime = msg.operationTime,
        segments = coroutineScope {
            msg.segments.map { segment ->
                async { transformEssenceSegment(segment) }
            }.awaitAll()
        },
    )
}

context(scope: MediaSourceScope)
internal suspend fun MilkyContext.transformEssenceSegment(segment: BotEssenceSegment): IncomingSegment {
    val logger = bot.client.createLogger("MessageTransform")
    return when (segment) {
        is BotEssenceSegment.Text -> IncomingSegment.Text(
            data = IncomingSegment.Text.Data(
                text = segment.text,
            ),
        )

        is BotEssenceSegment.Face -> IncomingSegment.Face(
            data = IncomingSegment.Face.Data(
                faceId = segment.faceId.toString(),
                isLarge = false,
            ),
        )

        is BotEssenceSegment.Image -> {
            val imageData = resolveUri(segment.imageUrl).readByteArrayAsync()
            val imageInfo = try {
                codec.getImageInfo(imageData)
            } catch (e: Exception) {
                if (e is CancellationException) {
                    currentCoroutineContext().ensureActive()
                }
                logger.w(e) { "解析精华消息图像信息失败，使用缺省值" }
                ImageInfo(
                    format = ImageFormat.PNG,
                    width = 300,
                    height = 300,
                )
            }
            IncomingSegment.Image(
                data = IncomingSegment.Image.Data(
                    resourceId = segment.imageUrl,
                    tempUrl = segment.imageUrl,
                    width = imageInfo.width,
                    height = imageInfo.height,
                    summary = "[图片]",
                    subType = "normal",
                ),
            )
        }

        is BotEssenceSegment.Video -> {
            // Also transform to image.
            val imageData = resolveUri(segment.thumbnailUrl).readByteArrayAsync()
            val imageInfo = codec.getImageInfo(imageData)
            IncomingSegment.Image(
                data = IncomingSegment.Image.Data(
                    resourceId = segment.thumbnailUrl,
                    tempUrl = segment.thumbnailUrl,
                    width = imageInfo.width,
                    height = imageInfo.height,
                    summary = "[图片]",
                    subType = "normal",
                ),
            )
        }
    }
}

internal fun ImageSubType.toMilkyString(): String = when (this) {
    ImageSubType.NORMAL -> "normal"
    ImageSubType.STICKER -> "sticker"
}

internal fun String.toImageSubType(): ImageSubType = when (this) {
    "normal" -> ImageSubType.NORMAL
    "sticker" -> ImageSubType.STICKER
    else -> ImageSubType.NORMAL
}

internal fun String.toMessageScene(): MessageScene = when (this) {
    "friend" -> MessageScene.FRIEND
    "group" -> MessageScene.GROUP
    "temp" -> MessageScene.TEMP
    else -> throw IllegalArgumentException("Unknown message scene: $this")
}
