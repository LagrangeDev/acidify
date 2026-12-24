package org.ntqqrev.acidify.internal.context

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.ntqqrev.acidify.model.sync.OnlineDevice

/**
 * In-memory per-session state for QQ Dataline (`0x211_0x7`) message decoding:
 * - caches online device `instanceId -> clientType` mappings for fallback terminal resolution;
 * - reassembles multi-packet `GenericSubCmd` (`size > 1`) text fragments by `sessionId`.
 */
internal class DatalineContext {
    private val mutex = Mutex()
    private val instClientTypes = LinkedHashMap<Int, Int>()
    private val textFragments = LinkedHashMap<Long, MutableMap<Int, ByteArray>>()

    suspend fun updateOnlineDevices(devices: List<OnlineDevice>) {
        mutex.withLock {
            instClientTypes.clear()
            for (dev in devices) {
                if (dev.instanceId != 0) {
                    val effectiveType = if (dev.newClientType != 0) dev.newClientType else dev.clientType
                    if (effectiveType != 0) {
                        instClientTypes[dev.instanceId] = effectiveType
                    }
                }
            }
        }
    }

    suspend fun getClientTypeByInstId(instId: Int): Int? {
        if (instId == 0) return null
        return mutex.withLock { instClientTypes[instId] }
    }

    /**
     * Buffers a fragment of a multi-packet Dataline text message (`size > 1`).
     * Returns the assembled bytes once all [totalSize] fragments have arrived, or `null` while waiting.
     */
    suspend fun accumulateTextFragment(
        sessionId: Long,
        totalSize: Int,
        index: Int,
        chunk: ByteArray,
    ): ByteArray? {
        if (totalSize <= 1 || sessionId == 0L) {
            return chunk
        }
        return mutex.withLock {
            val bucket = textFragments.getOrPut(sessionId) { LinkedHashMap() }
            bucket[index] = chunk
            if (textFragments.size > MAX_PENDING_SESSIONS) {
                val oldestKey = textFragments.entries.firstOrNull()?.key
                if (oldestKey != null && oldestKey != sessionId) {
                    textFragments.remove(oldestKey)
                }
            }
            if (bucket.size < totalSize) {
                return@withLock null
            }
            textFragments.remove(sessionId)
            val ordered = bucket.entries.sortedBy { it.key }.map { it.value }
            concatBytes(ordered)
        }
    }

    suspend fun clear() {
        mutex.withLock {
            instClientTypes.clear()
            textFragments.clear()
        }
    }

    companion object {
        private const val MAX_PENDING_SESSIONS = 128

        internal fun concatBytes(chunks: List<ByteArray>): ByteArray {
            if (chunks.isEmpty()) return byteArrayOf()
            if (chunks.size == 1) return chunks[0]
            var total = 0
            for (c in chunks) total += c.size
            val out = ByteArray(total)
            var offset = 0
            for (c in chunks) {
                c.copyInto(out, offset)
                offset += c.size
            }
            return out
        }
    }
}
