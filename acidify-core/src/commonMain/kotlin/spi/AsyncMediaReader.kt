package org.ntqqrev.acidify.spi

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.io.EOFException
import kotlinx.io.IOException
import kotlinx.io.RawSource
import kotlinx.io.buffered

/**
 * Asynchronous sequential byte reader for streaming [MediaSource] payloads.
 */
public interface AsyncMediaReader {
    /**
     * Reads up to [length] bytes into [dest] starting at [offset].
     * Returns the number of bytes read, or `-1` on EOF.
     */
    public suspend fun readAtMost(dest: ByteArray, offset: Int = 0, length: Int = dest.size - offset): Int

    /**
     * Closes and releases underlying reader resources.
     */
    public suspend fun close()
}

internal suspend fun AsyncMediaReader.readFully(
    dest: ByteArray,
    offset: Int = 0,
    length: Int = dest.size - offset,
) {
    require(offset >= 0 && length >= 0 && offset + length <= dest.size) {
        "Invalid range offset=$offset, length=$length, size=${dest.size}"
    }
    var remaining = length
    var currentOffset = offset
    while (remaining > 0) {
        val read = readAtMost(dest, currentOffset, remaining)
        if (read < 0) {
            throw EOFException(
                "MediaSource ended unexpectedly: expected $length bytes, got ${length - remaining} bytes",
            )
        }
        if (read == 0) {
            throw IOException("MediaSource returned 0 bytes without reaching EOF")
        }
        currentOffset += read
        remaining -= read
    }
}

internal suspend inline fun <R> AsyncMediaReader.use(block: (AsyncMediaReader) -> R): R {
    var primaryError: Throwable? = null
    try {
        return block(this)
    } catch (e: Throwable) {
        primaryError = e
        throw e
    } finally {
        withContext(NonCancellable) {
            try {
                close()
            } catch (closeError: Throwable) {
                primaryError?.addSuppressed(closeError) ?: throw closeError
            }
        }
    }
}

internal class RawSourceAsyncMediaReader(
    rawSource: RawSource,
) : AsyncMediaReader {
    private val source = rawSource.buffered()

    override suspend fun readAtMost(dest: ByteArray, offset: Int, length: Int): Int {
        require(offset >= 0 && length >= 0 && offset + length <= dest.size) {
            "Invalid range offset=$offset, length=$length, size=${dest.size}"
        }
        if (length == 0) return 0
        return source.readAtMostTo(dest, offset, offset + length)
    }

    override suspend fun close() {
        source.close()
    }
}
