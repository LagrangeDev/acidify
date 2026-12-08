package org.ntqqrev.acidify.js

import kotlinx.coroutines.await
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array
import org.ntqqrev.acidify.common.AsyncMediaReader
import org.ntqqrev.acidify.common.MediaSource
import kotlin.js.JsExport
import kotlin.js.JsName
import kotlin.js.Promise

private val checkArrayBufferView: (dynamic) -> Boolean =
    js("(function(v) { return ArrayBuffer.isView(v); })")
private val checkArrayBuffer: (dynamic) -> Boolean =
    js("(function(v) { return v instanceof ArrayBuffer; })")
private val checkAsyncIterable: (dynamic) -> Boolean =
    js("(function(v) { return typeof Symbol !== 'undefined' && typeof v[Symbol.asyncIterator] === 'function'; })")
private val openAsyncIterator: (dynamic) -> dynamic =
    js("(function(v) { return v[Symbol.asyncIterator](); })")

private suspend fun awaitIfThenable(value: dynamic): dynamic {
    return if (value != null && jsTypeOf(value.then) == "function") {
        value.unsafeCast<Promise<dynamic>>().await()
    } else {
        value
    }
}

private fun toInt8Array(chunk: dynamic): Int8Array {
    if (chunk == null) return Int8Array(0)
    if (checkArrayBufferView(chunk)) {
        return Int8Array(
            chunk.buffer.unsafeCast<ArrayBuffer>(),
            chunk.byteOffset.unsafeCast<Int>(),
            chunk.byteLength.unsafeCast<Int>(),
        )
    }
    if (checkArrayBuffer(chunk)) {
        return Int8Array(chunk.unsafeCast<ArrayBuffer>())
    }
    throw IllegalArgumentException(
        "Stream chunk must be an ArrayBufferView (e.g. Uint8Array, Buffer, Int8Array) or ArrayBuffer"
    )
}

private abstract class ChunkedJsAsyncMediaReader : AsyncMediaReader {
    private var currentChunk: Int8Array? = null
    private var currentOffset: Int = 0
    protected var done: Boolean = false
    protected var closed: Boolean = false

    protected abstract suspend fun pullChunk(): Int8Array?

    protected abstract suspend fun closeStream()

    override suspend fun readAtMost(dest: ByteArray, offset: Int, length: Int): Int {
        require(offset >= 0 && length >= 0 && offset + length <= dest.size) {
            "Invalid range offset=$offset, length=$length, size=${dest.size}"
        }
        check(!closed) { "Reader is closed" }
        if (length == 0) return 0

        while (currentChunk == null || currentOffset >= currentChunk!!.length) {
            if (done) return -1
            val next = pullChunk() ?: run {
                done = true
                currentChunk = null
                currentOffset = 0
                return -1
            }
            if (next.length > 0) {
                currentChunk = next
                currentOffset = 0
            }
        }

        val chunk = currentChunk!!
        val available = chunk.length - currentOffset
        val toCopy = minOf(length, available)
        val slice = if (currentOffset == 0 && toCopy == chunk.length) {
            chunk
        } else {
            chunk.subarray(currentOffset, currentOffset + toCopy)
        }
        dest.unsafeCast<Int8Array>().set(slice, offset)
        currentOffset += toCopy
        if (currentOffset >= chunk.length) {
            currentChunk = null
            currentOffset = 0
        }
        return toCopy
    }

    override suspend fun close() {
        if (closed) return
        closed = true
        currentChunk = null
        currentOffset = 0
        closeStream()
    }
}

private class WebReadableStreamAsyncMediaReader(
    private val reader: dynamic,
) : ChunkedJsAsyncMediaReader() {
    override suspend fun pullChunk(): Int8Array? {
        val result = awaitIfThenable(reader.read())
        if (result.done == true) {
            return null
        }
        return toInt8Array(result.value)
    }

    override suspend fun closeStream() {
        try {
            if (!done && jsTypeOf(reader.cancel) == "function") {
                awaitIfThenable(reader.cancel())
            }
        } finally {
            if (jsTypeOf(reader.releaseLock) == "function") {
                reader.releaseLock()
            }
        }
    }
}

private class AsyncIteratorMediaReader(
    private val iterator: dynamic,
) : ChunkedJsAsyncMediaReader() {
    override suspend fun pullChunk(): Int8Array? {
        val result = awaitIfThenable(iterator.next())
        if (result.done == true) {
            return null
        }
        return toInt8Array(result.value)
    }

    override suspend fun closeStream() {
        if (!done && jsTypeOf(iterator.`return`) == "function") {
            awaitIfThenable(iterator.`return`())
        }
    }
}

/**
 * 基于可重复打开的 JS 异步流工厂构造的 [MediaSource] 实现。
 *
 * [open] 每次被调用时应返回一个全新的流（可返回 Promise），支持：
 * - Node.js `Readable`（如 `fs.createReadStream(path)`）或任意 `AsyncIterable<Uint8Array | Buffer | Int8Array>`
 * - Web `ReadableStream<Uint8Array>`
 * - `AsyncIterator<Uint8Array | Buffer | Int8Array>`
 */
@JsExport
@JsName("StreamMediaSource")
@AcidifyJsWrapper
class JsStreamMediaSource(
    override val size: Long,
    private val open: () -> dynamic,
    private val onDispose: (() -> Unit)? = null,
) : MediaSource() {
    private var disposed = false

    init {
        require(size >= 0L) { "StreamMediaSource size cannot be negative: $size" }
    }

    @JsExport.Ignore
    override suspend fun openAsyncReader(): AsyncMediaReader {
        check(!disposed) { "StreamMediaSource has been disposed" }
        val stream = awaitIfThenable(open())
        require(stream != null) { "Stream factory returned null or undefined" }
        return when {
            jsTypeOf(stream.getReader) == "function" -> WebReadableStreamAsyncMediaReader(stream.getReader())
            checkAsyncIterable(stream) -> AsyncIteratorMediaReader(openAsyncIterator(stream))
            jsTypeOf(stream.next) == "function" -> AsyncIteratorMediaReader(stream)
            else -> throw IllegalArgumentException(
                "Stream factory must return a ReadableStream, AsyncIterable, or AsyncIterator"
            )
        }
    }

    override fun dispose() {
        if (disposed) return
        disposed = true
        onDispose?.invoke()
    }

    override fun toString(): String = "StreamMediaSource(size=$size)"
}
