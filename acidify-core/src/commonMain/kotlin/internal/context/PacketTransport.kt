package org.ntqqrev.acidify.internal.context

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.ntqqrev.acidify.TransportConfig
import org.ntqqrev.acidify.logging.Logger
import org.ntqqrev.acidify.model.RawSsoPush
import org.ntqqrev.acidify.model.SsoResponse
import kotlin.random.Random

/**
 * Low-level MSF TCP/SSO transport with explicit lifecycle.
 *
 * Construction performs no network I/O; callers drive [connect] and [disconnect] explicitly,
 * and transport disconnects are reported upward via [onDisconnect] rather than reconnecting silently.
 */
internal class PacketTransport(
    private val config: TransportConfig,
    private val logger: Logger,
    private val onPush: suspend (RawSsoPush) -> Unit,
    private val onDisconnect: suspend (String, Throwable?) -> Unit,
) {
    private val lifecycleMutex = Mutex()
    private val sequence = atomic(Random.nextInt(0x10000, 0x20000))
    private var connected by atomic(false)

    val isConnected: Boolean
        get() = connected

    fun nextSequence(): Int = sequence.getAndIncrement()

    suspend fun connect() {
        lifecycleMutex.withLock {
            if (connected) return
            logger.d { "Connecting transport to ${config.host}:${config.port}" }
            // TODO: open Ktor TCP socket and start frame reader loop -> onPush / onDisconnect
            connected = true
        }
    }

    suspend fun disconnect(reason: String = "Disconnected by client") {
        lifecycleMutex.withLock {
            if (!connected) return
            connected = false
            logger.d { "Closing transport: $reason" }
            // TODO: close socket and fail pending SSO requests
            onDisconnect(reason, null)
        }
    }

    suspend fun sendPacket(
        cmd: String,
        payload: ByteArray,
        timeoutMillis: Long = 10_000L,
    ): SsoResponse {
        check(connected) { "Transport is not connected" }
        val seq = nextSequence()
        logger.v { "sendPacket(cmd=$cmd, seq=$seq, size=${payload.size}, timeout=${timeoutMillis}ms)" }
        TODO("Implement SSO frame encoding/decoding over TCP socket")
    }
}
