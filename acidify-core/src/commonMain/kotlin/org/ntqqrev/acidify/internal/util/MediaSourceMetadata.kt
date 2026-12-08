package org.ntqqrev.acidify.internal.util

import kotlinx.io.buffered
import kotlinx.io.readTo
import org.ntqqrev.acidify.common.MediaSource
import org.ntqqrev.acidify.internal.crypto.hash.HashStream
import org.ntqqrev.acidify.internal.crypto.hash.createMd5Stream
import org.ntqqrev.acidify.internal.crypto.hash.createSha1Stream

private const val TRI_SHA1_SAMPLE_SIZE = 30 * 1024 * 1024
private const val TRI_SHA1_SLICE_SIZE = 10 * 1024 * 1024
private const val DEFAULT_SCAN_BUFFER_SIZE = 64 * 1024
private const val MD510M_SIZE = 10002432

internal class MediaSourceMetadata(
    val size: Long,
    val md5: ByteArray,
    val sha1: ByteArray,
    val triSha1: ByteArray,
    val md510M: ByteArray,
) {
    companion object {
        internal fun from(source: MediaSource): MediaSourceMetadata {
            val md5Stream = createMd5Stream()
            val sha1Stream = createSha1Stream()
            val md510MStream = createMd5Stream()
            val triSha1Stream = createSha1Stream()

            val size = source.size
            val useFullTriSample = size <= TRI_SHA1_SAMPLE_SIZE.toLong()
            val middleStart = if (useFullTriSample) {
                0L
            } else {
                (size / 2) - (TRI_SHA1_SLICE_SIZE / 2).toLong()
            }
            val tailStart = if (useFullTriSample) {
                0L
            } else {
                size - TRI_SHA1_SLICE_SIZE.toLong()
            }

            val rawSource = source.openRawSource()
            val bufferedSource = rawSource.buffered()
            val buffer = ByteArray(DEFAULT_SCAN_BUFFER_SIZE)
            var offset = 0L

            try {
                while (offset < size) {
                    val chunkSize = minOf(buffer.size.toLong(), size - offset).toInt()
                    bufferedSource.readTo(buffer, 0, chunkSize)

                    md5Stream.update(buffer, 0, chunkSize)
                    sha1Stream.update(buffer, 0, chunkSize)

                    val remainingMd510MBytes = MD510M_SIZE.toLong() - offset
                    if (remainingMd510MBytes > 0L) {
                        val md510MChunkSize = minOf(chunkSize.toLong(), remainingMd510MBytes).toInt()
                        md510MStream.update(buffer, 0, md510MChunkSize)
                    }

                    if (useFullTriSample) {
                        triSha1Stream.update(buffer, 0, chunkSize)
                    } else {
                        updateIntersection(
                            stream = triSha1Stream,
                            src = buffer,
                            srcOffset = offset,
                            srcLength = chunkSize,
                            rangeStart = 0L,
                            rangeEnd = TRI_SHA1_SLICE_SIZE.toLong(),
                        )
                        updateIntersection(
                            stream = triSha1Stream,
                            src = buffer,
                            srcOffset = offset,
                            srcLength = chunkSize,
                            rangeStart = middleStart,
                            rangeEnd = middleStart + TRI_SHA1_SLICE_SIZE.toLong(),
                        )
                        updateIntersection(
                            stream = triSha1Stream,
                            src = buffer,
                            srcOffset = offset,
                            srcLength = chunkSize,
                            rangeStart = tailStart,
                            rangeEnd = tailStart + TRI_SHA1_SLICE_SIZE.toLong(),
                        )
                    }

                    offset += chunkSize
                }
            } finally {
                bufferedSource.close()
            }

            val sizeBytes = ByteArray(8)
            for (i in 0 until 8) {
                sizeBytes[i] = ((size shr (i * 8)) and 0xFF).toByte()
            }
            triSha1Stream.update(sizeBytes, 0, sizeBytes.size)

            return MediaSourceMetadata(
                size = size,
                md5 = md5Stream.digest(),
                sha1 = sha1Stream.digest(),
                triSha1 = triSha1Stream.digest(),
                md510M = md510MStream.digest(),
            )
        }
    }
}

private fun updateIntersection(
    stream: HashStream,
    src: ByteArray,
    srcOffset: Long,
    srcLength: Int,
    rangeStart: Long,
    rangeEnd: Long,
) {
    val chunkEnd = srcOffset + srcLength
    val copyStart = maxOf(srcOffset, rangeStart)
    val copyEnd = minOf(chunkEnd, rangeEnd)
    if (copyStart >= copyEnd) {
        return
    }
    val srcStartIndex = (copyStart - srcOffset).toInt()
    val length = (copyEnd - copyStart).toInt()
    stream.update(src, srcStartIndex, length)
}
