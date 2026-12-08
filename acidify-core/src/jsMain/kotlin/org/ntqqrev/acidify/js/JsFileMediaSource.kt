package org.ntqqrev.acidify.js

import kotlinx.coroutines.await
import org.khronos.webgl.ArrayBufferView
import org.khronos.webgl.Int8Array
import org.ntqqrev.acidify.common.AsyncMediaReader
import org.ntqqrev.acidify.common.MediaSource
import kotlin.js.JsExport
import kotlin.js.JsName
import kotlin.js.JsStatic
import kotlin.js.Promise

internal external interface NodeBigIntStats {
    val size: Long
    fun isFile(): Boolean
}

internal external interface NodeFileReadResult {
    val bytesRead: Int
}

internal external interface NodeFileHandle {
    fun read(buffer: ArrayBufferView, offset: Int, length: Int, position: Int?): Promise<NodeFileReadResult>
    fun close(): Promise<Unit>
}

private val bigintStatOptions: dynamic = js("({ bigint: true })")

private fun statFileSizeSync(path: String): Long {
    val stats = statSync(path, bigintStatOptions)
    require(stats.isFile()) { "Path is not a regular file: $path" }
    return stats.size
}

private class NodeFileAsyncMediaReader(
    private val handle: NodeFileHandle,
) : AsyncMediaReader {
    private var closed = false

    override suspend fun readAtMost(dest: ByteArray, offset: Int, length: Int): Int {
        require(offset >= 0 && length >= 0 && offset + length <= dest.size) {
            "Invalid range offset=$offset, length=$length, size=${dest.size}"
        }
        check(!closed) { "Reader is closed" }
        if (length == 0) return 0
        val result = handle.read(dest.unsafeCast<Int8Array>(), offset, length, null).await()
        return if (result.bytesRead == 0) -1 else result.bytesRead
    }

    override suspend fun close() {
        if (closed) return
        closed = true
        handle.close().await()
    }
}

/**
 * 基于 Node.js 本地文件路径构造的异步 [MediaSource] 实现。
 * 每次读取按需通过 `node:fs/promises` 打开文件句柄并直接读入目标缓冲区，避免将整个文件加载到内存。
 */
@JsExport
@JsName("FileMediaSource")
@AcidifyJsWrapper
class JsFileMediaSource(
    val path: String,
    override val size: Long = statFileSizeSync(path),
) : MediaSource() {
    init {
        require(size >= 0L) { "FileMediaSource size cannot be negative: $size" }
    }

    @JsExport.Ignore
    override suspend fun openAsyncReader(): AsyncMediaReader {
        val handle = open(path, "r").await()
        return NodeFileAsyncMediaReader(handle)
    }

    override fun readByteArray(): ByteArray {
        val buf = readFileSync(path)
        return Int8Array(buf.buffer, buf.byteOffset, buf.byteLength).unsafeCast<ByteArray>().copyOf()
    }

    override fun dispose() {
        // No-op: file handles are opened and closed per read pass
    }

    override fun toString(): String = "FileMediaSource(path=$path, size=$size)"

    companion object {
        /**
         * 异步查询文件大小并构造 [JsFileMediaSource]。
         */
        @JsStatic
        fun open(path: String): Promise<JsFileMediaSource> =
            stat(path, bigintStatOptions).then { stats ->
                require(stats.isFile()) { "Path is not a regular file: $path" }
                JsFileMediaSource(path, stats.size)
            }
    }
}
