package org.ntqqrev.acidify.spi

import kotlinx.io.RawSource
import kotlinx.io.buffered
import kotlinx.io.readByteArray

/**
 * Reusable, disposable media byte source supporting both synchronous [RawSource]
 * and asynchronous [AsyncMediaReader] streaming.
 */
public abstract class MediaSource {
    public abstract val size: Long

    public open fun openRawSource(): RawSource {
        throw UnsupportedOperationException(
            "${this::class.simpleName} does not support synchronous openRawSource(); use openAsyncReader() instead.",
        )
    }

    public open suspend fun openAsyncReader(): AsyncMediaReader =
        RawSourceAsyncMediaReader(openRawSource())

    public open fun readByteArray(): ByteArray =
        openRawSource().buffered().use { source -> source.readByteArray() }

    public open suspend fun readByteArrayAsync(): ByteArray {
        val total = size
        require(total in 0L..Int.MAX_VALUE.toLong()) {
            "MediaSource size $total exceeds ByteArray capacity"
        }
        val result = ByteArray(total.toInt())
        if (result.isEmpty()) return result
        openAsyncReader().use { reader ->
            reader.readFully(result)
        }
        return result
    }

    /**
     * Releases underlying resources. Callers own disposal; `acidify-core` never calls this implicitly.
     */
    public abstract fun dispose()

    public companion object {
        public fun ByteArray.toMediaSource(): MediaSource = ByteArrayMediaSource(this)
    }
}
