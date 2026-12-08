package org.ntqqrev.acidify.common

import kotlinx.io.RawSource
import kotlinx.io.buffered
import kotlinx.io.readByteArray
import kotlin.js.JsExport

/**
 * 表示可重复使用、可释放的媒体资源
 */
@JsExport
abstract class MediaSource {
    /**
     * 资源的体积
     */
    abstract val size: Long

    /**
     * 打开一个全新的、用于同步访问该资源的 [RawSource] 实例。
     * 若实现类仅支持异步读取（如 JS 异步流），可不覆写该方法而覆写 [openAsyncReader]。
     */
    @JsExport.Ignore
    open fun openRawSource(): RawSource {
        throw UnsupportedOperationException(
            "${this::class.simpleName} does not support synchronous openRawSource(); use openAsyncReader() instead."
        )
    }

    /**
     * 打开一个全新的、用于异步读取该资源的 [AsyncMediaReader] 实例。
     * 默认基于 [openRawSource] 实现。
     */
    @JsExport.Ignore
    open suspend fun openAsyncReader(): AsyncMediaReader {
        return RawSourceAsyncMediaReader(openRawSource())
    }

    /**
     * 直接将该 [MediaSource] 的内容读取到一个 [ByteArray] 中。
     */
    open fun readByteArray(): ByteArray {
        return openRawSource().buffered().use { source ->
            source.readByteArray()
        }
    }

    /**
     * 异步将该 [MediaSource] 的内容读取到一个 [ByteArray] 中。
     */
    @JsExport.Ignore
    open suspend fun readByteArrayAsync(): ByteArray {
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
     * 在资源使用完毕后释放该资源。
     * 注意 `acidify-core` 的各个 API 都不会主动调用该方法，因此需要调用方主动释放资源。
     */
    abstract fun dispose()

    companion object {
        @JsExport.Ignore
        fun ByteArray.toMediaSource(): MediaSource = ByteArrayMediaSource(this)
    }
}
