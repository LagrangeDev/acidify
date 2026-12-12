package org.ntqqrev.acidify.milky

import org.ntqqrev.acidify.model.message.ImageFormat
import org.ntqqrev.acidify.spi.MediaSource
import kotlin.time.Duration

public interface Codec {
    public suspend fun getImageInfo(input: ByteArray): ImageInfo

    public suspend fun audioToPcm(input: ByteArray): ByteArray

    public suspend fun silkEncode(input: ByteArray): ByteArray

    public suspend fun calculatePcmDuration(
        input: ByteArray,
        bitDepth: Int = 16,
        channelCount: Int = 1,
        sampleRate: Int = 24000,
    ): Duration

    context(scope: MediaSourceScope)
    public suspend fun getVideoInfo(videoSource: MediaSource): VideoInfo

    context(scope: MediaSourceScope)
    public suspend fun getVideoFirstFrameJpg(videoSource: MediaSource): ByteArray
}

public data class ImageInfo(
    public val format: ImageFormat,
    public val width: Int,
    public val height: Int,
)

public data class VideoInfo(
    public val width: Int,
    public val height: Int,
    public val duration: Duration,
)
