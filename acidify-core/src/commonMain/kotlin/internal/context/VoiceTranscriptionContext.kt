package org.ntqqrev.acidify.internal.context

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * In-memory per-session reassembler for `0x210_0x3d` (`PttTransPush`) voice-to-text pushes.
 *
 * Mirrors NTQQ `PttTransWorker::ParseTransPtt` / `UpdatePacket` / `TryGenContinuouslyText`:
 * - deduplicates chunks per segment via a 32-bit bitmask on `seq & 0x1f`;
 * - places UTF-8 chunk bytes at byte offset `pos` into a `total`-byte buffer until `receivedBytes >= total`;
 * - supports multi-segment streaming pushes (`outer f3`, `curIdx`, `needFix` via `f31`) by advancing
 *   `startIdx` and pruning superseded `< curIdx` segments on fixed revisions;
 * - expires stale incomplete sessions after 20 seconds (`0x4e20` ms).
 */
internal class VoiceTranscriptionContext {
    private val mutex = Mutex()
    private val sessions = LinkedHashMap<Long, Session>()

    private class Packet {
        var complete: Boolean = false
        var expectedTotal: Int = 0
        var receivedBytes: Int = 0
        var seqBits: Int = 0
        var buffer: ByteArray = ByteArray(0)

        fun update(pos: Int, len: Int, total: Int, seq: Int, text: String): Boolean {
            if (complete) return true
            val seqBit = seq and 0x1F
            val mask = 1 shl seqBit
            if ((seqBits and mask) != 0) {
                return complete
            }

            val chunkBytes = text.encodeToByteArray()
            if (total <= 0 || len >= total) {
                buffer = chunkBytes
                expectedTotal = chunkBytes.size
                receivedBytes = chunkBytes.size
                seqBits = seqBits or mask
                complete = true
                return true
            }

            if (total > MAX_BUFFER_BYTES) {
                return false
            }

            if (buffer.size < total) {
                val resized = ByteArray(total)
                if (buffer.isNotEmpty()) {
                    buffer.copyInto(resized, destinationOffset = 0, startIndex = 0, endIndex = buffer.size)
                }
                buffer = resized
            }
            expectedTotal = total
            seqBits = seqBits or mask

            val safePos = pos.coerceIn(0, buffer.size)
            val copyLen = chunkBytes.size.coerceAtMost(buffer.size - safePos)
            if (copyLen > 0) {
                chunkBytes.copyInto(buffer, destinationOffset = safePos, startIndex = 0, endIndex = copyLen)
            }
            receivedBytes += if (len > 0) len else chunkBytes.size
            complete = receivedBytes >= expectedTotal
            return complete
        }

        fun decodeText(): String {
            var end = buffer.size
            while (end > 0 && buffer[end - 1] == 0.toByte()) {
                end--
            }
            return buffer.decodeToString(startIndex = 0, endIndex = end)
        }
    }

    private class Session(
        var lastUpdated: TimeMark,
    ) {
        var startIdx: Int = 0
        var maxIdx: Int = -1
        val packets = LinkedHashMap<Int, Packet>()
    }

    suspend fun clearSession(msgId: Long) {
        mutex.withLock {
            sessions.remove(msgId)
        }
    }

    suspend fun clear() {
        mutex.withLock {
            sessions.clear()
        }
    }

    /**
     * Feeds a push chunk into the reassembler.
     *
     * Returns the assembled text ready to emit, or `null` while waiting for additional chunks
     * or if the packet is stale/invalid.
     */
    suspend fun accumulate(
        msgId: Long,
        isStream: Boolean,
        curIdx: Int,
        needFix: Boolean,
        pos: Int,
        len: Int,
        total: Int,
        seq: Int,
        text: String,
    ): String? = mutex.withLock {
        val now = TimeSource.Monotonic.markNow()
        pruneExpiredLocked()

        if (!isStream && (total <= 0 || len >= total) && msgId !in sessions) {
            return@withLock text
        }

        val session = sessions.getOrPut(msgId) { Session(now) }
        session.lastUpdated = now
        enforceCapacityLocked(msgId)

        if (curIdx < session.startIdx) {
            return@withLock null
        }
        if (curIdx > session.maxIdx) {
            session.maxIdx = curIdx
        }

        val packet = session.packets.getOrPut(curIdx) { Packet() }
        val packetComplete = packet.update(pos = pos, len = len, total = total, seq = seq, text = text)
        if (!packetComplete) {
            return@withLock null
        }

        if (needFix) {
            for (idx in session.startIdx until curIdx) {
                session.packets.remove(idx)
            }
            session.startIdx = curIdx
        }

        val sb = StringBuilder()
        var hasComplete = false
        for (idx in session.startIdx..session.maxIdx) {
            val pkt = session.packets[idx]
            if (pkt != null && pkt.complete) {
                sb.append(pkt.decodeText())
                hasComplete = true
            } else {
                break
            }
        }

        if (!isStream) {
            sessions.remove(msgId)
        }
        if (!hasComplete) null else sb.toString()
    }

    private fun pruneExpiredLocked() {
        val iter = sessions.entries.iterator()
        while (iter.hasNext()) {
            val entry = iter.next()
            if (entry.value.lastUpdated.elapsedNow() >= SESSION_TTL) {
                iter.remove()
            }
        }
    }

    private fun enforceCapacityLocked(keepMsgId: Long) {
        while (sessions.size > MAX_PENDING_SESSIONS) {
            val oldest = sessions.entries.firstOrNull { it.key != keepMsgId }?.key ?: break
            sessions.remove(oldest)
        }
    }

    companion object {
        private val SESSION_TTL = 20.seconds
        private const val MAX_PENDING_SESSIONS = 128
        private const val MAX_BUFFER_BYTES = 1024 * 1024
    }
}
