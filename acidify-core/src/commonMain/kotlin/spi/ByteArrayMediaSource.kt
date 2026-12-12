package org.ntqqrev.acidify.spi

import kotlinx.io.Buffer
import kotlinx.io.RawSource

/**
 * In-memory [MediaSource] backed directly by a [ByteArray].
 */
public class ByteArrayMediaSource(
    private val data: ByteArray,
) : MediaSource() {
    override val size: Long
        get() = data.size.toLong()

    override fun openRawSource(): RawSource = ByteArrayRawSource(data)

    override fun dispose() {
        // No-op; memory is reclaimed by GC.
    }

    override fun readByteArray(): ByteArray = data

    override suspend fun readByteArrayAsync(): ByteArray = data

    override fun toString(): String = "ByteArrayMediaSource(size=$size)"

    private class ByteArrayRawSource(
        private val data: ByteArray,
    ) : RawSource {
        private var offset: Int = 0
        private var closed: Boolean = false

        override fun readAtMostTo(sink: Buffer, byteCount: Long): Long {
            check(!closed) { "Source is closed." }
            require(byteCount >= 0L) { "byteCount: $byteCount" }

            if (offset >= data.size) {
                return -1L
            }

            val readCount = minOf(byteCount, (data.size - offset).toLong()).toInt()
            sink.write(data, offset, offset + readCount)
            offset += readCount
            return readCount.toLong()
        }

        override fun close() {
            closed = true
        }
    }
}
