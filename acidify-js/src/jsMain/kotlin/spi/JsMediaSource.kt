package org.ntqqrev.acidify.js.spi

import kotlinx.coroutines.await
import kotlinx.js.JsPlainObject
import org.ntqqrev.acidify.spi.AsyncMediaReader
import org.ntqqrev.acidify.spi.MediaSource
import kotlin.js.Promise

@JsExport
@JsPlainObject
@JsName("AsyncMediaReader")
public external interface JsAsyncMediaReader {
    public val read: (maxBytes: Int) -> Promise<ByteArray?>
    public val close: () -> Promise<Unit>
}

@JsExport
@JsPlainObject
@JsName("MediaSource")
public external interface JsMediaSource {
    public val size: Long
    public val openReader: () -> JsAsyncMediaReader
}

@JsExport
@JsName("MediaSources")
public object JsMediaSources {
    public fun fromBytes(data: ByteArray): JsMediaSource {
        val source: dynamic = js("({})")
        val openReaderFn: () -> JsAsyncMediaReader = { createByteArrayReader(data) }
        source.size = data.size.toLong()
        source.openReader = openReaderFn
        return source.unsafeCast<JsMediaSource>()
    }
}

private fun createByteArrayReader(data: ByteArray): JsAsyncMediaReader {
    var offset = 0
    var closed = false
    val reader: dynamic = js("({})")
    val readFn: (Int) -> Promise<ByteArray?> = { maxBytes ->
        when {
            closed -> Promise.reject(IllegalStateException("AsyncMediaReader is already closed"))
            maxBytes < 0 -> Promise.reject(
                IllegalArgumentException("maxBytes must be non-negative: $maxBytes"),
            )

            offset >= data.size -> Promise.resolve<ByteArray?>(null)
            maxBytes == 0 -> Promise.resolve<ByteArray?>(ByteArray(0))
            else -> {
                val count = minOf(maxBytes, data.size - offset)
                val chunk = data.copyOfRange(offset, offset + count)
                offset += count
                Promise.resolve<ByteArray?>(chunk)
            }
        }
    }
    val closeFn: () -> Promise<Unit> = {
        closed = true
        Promise.resolve(Unit)
    }
    reader.read = readFn
    reader.close = closeFn
    return reader.unsafeCast<JsAsyncMediaReader>()
}

internal fun JsMediaSource.asKotlin(): MediaSource = object : MediaSource() {
    override val size: Long
        get() = this@asKotlin.size

    override suspend fun openAsyncReader(): AsyncMediaReader {
        val jsReader = this@asKotlin.openReader()
        return object : AsyncMediaReader {
            private var leftover: ByteArray? = null
            private var leftoverOffset: Int = 0

            override suspend fun readAtMost(dest: ByteArray, offset: Int, length: Int): Int {
                require(offset >= 0 && length >= 0 && offset + length <= dest.size) {
                    "Invalid range offset=$offset, length=$length, size=${dest.size}"
                }
                if (length == 0) return 0

                val pending = leftover
                if (pending != null) {
                    val available = pending.size - leftoverOffset
                    val toCopy = minOf(length, available)
                    pending.copyInto(
                        destination = dest,
                        destinationOffset = offset,
                        startIndex = leftoverOffset,
                        endIndex = leftoverOffset + toCopy,
                    )
                    leftoverOffset += toCopy
                    if (leftoverOffset >= pending.size) {
                        leftover = null
                        leftoverOffset = 0
                    }
                    return toCopy
                }

                val chunk = jsReader.read(length).await()
                if (chunk == null || chunk.isEmpty()) {
                    return -1
                }
                if (chunk.size <= length) {
                    chunk.copyInto(dest, destinationOffset = offset)
                    return chunk.size
                }
                chunk.copyInto(
                    destination = dest,
                    destinationOffset = offset,
                    startIndex = 0,
                    endIndex = length,
                )
                leftover = chunk
                leftoverOffset = length
                return length
            }

            override suspend fun close() {
                leftover = null
                leftoverOffset = 0
                jsReader.close().await()
            }
        }
    }

    override fun dispose() {
        // JS caller owns underlying stream resources.
    }
}
