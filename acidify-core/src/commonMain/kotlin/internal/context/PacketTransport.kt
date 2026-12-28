@file:OptIn(UnsafeAcidifyApi::class)

package org.ntqqrev.acidify.internal.context

import io.ktor.network.selector.*
import io.ktor.network.sockets.*
import io.ktor.utils.io.*
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.Buffer
import kotlinx.io.IOException
import org.ntqqrev.acidify.TransportConfig
import org.ntqqrev.acidify.UnsafeAcidifyApi
import org.ntqqrev.acidify.internal.proto.system.SsoSecureInfo
import org.ntqqrev.acidify.internal.service.EncryptType
import org.ntqqrev.acidify.internal.service.RequestType
import org.ntqqrev.acidify.internal.util.readUInt32BE
import org.ntqqrev.acidify.logging.Logger
import org.ntqqrev.acidify.model.KickInfo
import org.ntqqrev.acidify.model.RawSsoPacket
import org.ntqqrev.acidify.model.SsoResponse
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/**
 * Explicit-lifecycle MSF TCP/SSO transport.
 *
 * Construction performs no network I/O. Callers control [connect] and [disconnect] explicitly,
 * and unexpected socket drops are reported via [onDisconnect] rather than reconnecting silently.
 */
internal class PacketTransport(
    private val scope: CoroutineScope,
    private val config: TransportConfig,
    private val driver: ProtocolDriver,
    private val logger: Logger,
    private val onOutgoing: (command: String, sequence: Int, payload: ByteArray) -> Unit,
    private val onResponse: (SsoResponse) -> Unit,
    private val onPush: suspend (RawSsoPacket.Push) -> Unit,
    private val onDisconnect: suspend (
        reason: String,
        cause: Throwable?,
        kickInfo: KickInfo?,
        reconnectable: Boolean,
    ) -> Unit,
) {
    private val lifecycleMutex = Mutex()
    private var lifecycleGeneration = 0L
    private var activeConnect: ConnectAttempt? = null
    private val sequence = atomic(Random.nextInt(0x10000, 0x20000))
    private val activeSession = atomic<ActiveSession?>(null)

    val isConnected: Boolean
        get() = activeSession.value?.isDisconnected == false

    fun nextSequence(): Int = sequence.getAndIncrement()

    suspend fun connect() {
        val existing = activeSession.value
        if (existing != null && !existing.isDisconnected) return

        var inFlight: ConnectAttempt? = null
        val attempt = lifecycleMutex.withLock {
            val current = activeSession.value
            if (current != null && !current.isDisconnected) return

            val pending = activeConnect
            if (pending != null) {
                inFlight = pending
                null
            } else {
                ConnectAttempt(++lifecycleGeneration).also { activeConnect = it }
            }
        }
        inFlight?.let {
            it.completion.await()
            return
        }
        val ownedAttempt = attempt ?: return

        var selectorManager: SelectorManager? = null
        var session: ActiveSession? = null
        var installed = false
        var failure: Throwable? = null
        try {
            ownedAttempt.checkActive()
            logger.d { "Connecting to ${config.host}:${config.port}" }
            val manager = SelectorManager(scope.coroutineContext)
            selectorManager = manager
            val connectedSocket = withTimeoutOrNull(config.connectTimeoutMillis.milliseconds) {
                coroutineScope {
                    val connectDeferred = async {
                        aSocket(manager).tcp().connect(config.host, config.port) {
                            keepAlive = true
                        }.also { ownedAttempt.recordSocket(it) }
                    }
                    ownedAttempt.bind(connectDeferred)
                    connectDeferred.await()
                }
            } ?: throw IOException(
                "Connection to ${config.host}:${config.port} timed out after ${config.connectTimeoutMillis}ms",
            )

            ownedAttempt.checkActive()
            val newSession = ActiveSession(connectedSocket, manager)
            session = newSession
            val reader = scope.launch(ReceiveLoopMarker, start = CoroutineStart.LAZY) {
                runReceiveLoop(newSession)
            }
            newSession.readerJob = reader

            val accepted = withContext(NonCancellable) {
                lifecycleMutex.withLock {
                    if (activeConnect === ownedAttempt && lifecycleGeneration == ownedAttempt.generation) {
                        activeConnect = null
                        activeSession.value = newSession
                        reader.start()
                        true
                    } else {
                        false
                    }
                }
            }
            if (!accepted) {
                reader.cancel()
                throw CancellationException("Connection cancelled")
            }
            installed = true
            ownedAttempt.completion.complete(Unit)
            logger.d { "Connected to ${config.host}:${config.port}" }
        } catch (e: Throwable) {
            failure = e
            throw e
        } finally {
            if (!installed) {
                withContext(NonCancellable) {
                    lifecycleMutex.withLock {
                        if (activeConnect === ownedAttempt) {
                            activeConnect = null
                        }
                    }
                    val cause = failure ?: CancellationException("Connection cancelled")
                    val createdSession = session
                    if (createdSession != null) {
                        try {
                            createdSession.abort(cause)
                        } catch (_: Throwable) {
                        }
                    } else {
                        try {
                            ownedAttempt.closeOpenedSocket()
                        } catch (_: Throwable) {
                        }
                    }
                    try {
                        selectorManager?.close()
                    } catch (_: Throwable) {
                    }
                    ownedAttempt.completion.completeExceptionally(cause)
                }
            }
        }
    }

    fun markTerminalDisconnect(
        reason: String,
        cause: Throwable? = null,
        kickInfo: KickInfo? = null,
        reconnectable: Boolean = false,
    ): Boolean {
        val session = activeSession.value ?: return false
        return session.markTerminalDisconnect(
            TerminalDisconnect(
                reason = reason,
                cause = cause,
                kickInfo = kickInfo,
                reconnectable = reconnectable,
            ),
        )
    }

    suspend fun disconnect(
        reason: String = "Disconnected by client",
        cause: Throwable? = null,
        kickInfo: KickInfo? = null,
        reconnectable: Boolean = true,
    ) {
        val callerJob = currentCoroutineContext()[Job]
        val session = lifecycleMutex.withLock {
            lifecycleGeneration++
            activeConnect?.let { attempt ->
                activeConnect = null
                attempt.cancel(CancellationException(reason, cause))
            }
            activeSession.getAndSet(null)
        } ?: return
        withContext(NonCancellable) {
            teardownSession(
                session = session,
                reason = reason,
                cause = cause,
                kickInfo = kickInfo,
                reconnectable = reconnectable,
                callerJob = callerJob,
            )
        }
    }

    suspend fun startHeartbeat(block: suspend CoroutineScope.() -> Unit) {
        val session = activeSession.value ?: throw IOException("Transport is not connected")
        session.startHeartbeat(scope, block)
    }

    suspend fun stopHeartbeat() {
        activeSession.value?.stopHeartbeat()
    }

    suspend fun sendPacket(
        command: String,
        payload: ByteArray,
        sequence: Int = nextSequence(),
        ssoReservedMsgType: Int = driver.defaultSsoReservedMsgType,
        timeoutMillis: Long = 10_000L,
        requestType: RequestType = RequestType.D2Auth,
        encryptType: EncryptType = EncryptType.WithD2Key,
        ssoSecureInfo: SsoSecureInfo? = null,
        authenticating: Boolean = false,
        disconnectOnTimeout: Boolean = false,
    ): SsoResponse {
        val session = activeSession.value ?: throw IOException("Transport is not connected")
        val packet = SsoCodec.encode(
            parameters = packetParameters(authenticating),
            request = PacketRequest(
                command = command,
                sequence = sequence,
                payload = payload,
                ssoReservedMsgType = ssoReservedMsgType,
                requestType = requestType,
                encryptType = encryptType,
                ssoSecureInfo = ssoSecureInfo,
            ),
        )
        var sent = false
        val start = TimeSource.Monotonic.markNow()
        val onReaderCoroutine = currentCoroutineContext()[ReceiveLoopMarkerKey] != null
        return try {
            withTimeout(timeoutMillis.milliseconds) {
                session.request(sequence, packet) {
                    sent = true
                    logger.v { "[seq=$sequence] -> $command" }
                    onOutgoing(command, sequence, payload)
                }
            }
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            if (e is TimeoutCancellationException) {
                logger.w {
                    "SSO request timed out after ${start.elapsedNow()} (limit=${timeoutMillis}ms): " +
                            "[seq=$sequence] cmd=$command sent=$sent onReader=$onReaderCoroutine " +
                            "otherPending=${session.pending.size()} disconnected=${session.isDisconnected}"
                }
            }
            val fatal = session.isDisconnected || when (e) {
                is ClosedByteChannelException,
                is ClosedWriteChannelException,
                is IOException -> true

                is TimeoutCancellationException -> disconnectOnTimeout
                else -> false
            }
            if (fatal) {
                reportTransportFailure(session, "Transport failure while sending $command", e)
            }
            throw e
        }
    }

    private fun packetParameters(authenticating: Boolean): PacketParameters {
        val session = driver.session
        val appInfo = driver.appInfo
        return PacketParameters(
            uin = session.uin,
            uid = session.uid,
            subAppId = appInfo.subAppId,
            currentVersion = appInfo.currentVersion,
            d2 = if (authenticating) ByteArray(0) else session.d2,
            d2Key = if (authenticating) ByteArray(16) else session.d2Key,
            a2 = if (authenticating) ByteArray(0) else session.a2,
            guid = session.guid,
            ntCoreVersion = driver.ntCoreVersion,
        )
    }

    private suspend fun runReceiveLoop(session: ActiveSession) {
        var disconnectReason = "Connection closed"
        var disconnectCause: Throwable? = null
        try {
            while (currentCoroutineContext().isActive) {
                val frame = session.readFrame()
                val sso = SsoCodec.decode(frame, driver.session.d2Key)
                logger.v { "[seq=${sso.sequence}] <- ${sso.command} (code=${sso.retCode})" }
                if (session.pending.complete(sso)) {
                    onResponse(sso)
                    continue
                }
                if (session.isTerminating) {
                    continue
                }
                if (session.recentPushSequences.isDuplicate(sso.sequence)) {
                    logger.v { "Ignoring duplicate push [seq=${sso.sequence}] <- ${sso.command}" }
                    continue
                }
                val pushStart = TimeSource.Monotonic.markNow()
                onPush(RawSsoPacket.Push(sso.command, sso.sequence, sso.response))
                val pushCost = pushStart.elapsedNow()
                if (pushCost > SLOW_PUSH_WARN_THRESHOLD) {
                    logger.w { "Slow onPush [seq=${sso.sequence}] ${sso.command} took $pushCost" }
                }
            }
        } catch (e: CancellationException) {
            disconnectReason = e.message ?: "Connection cancelled"
            disconnectCause = e
        } catch (e: Throwable) {
            disconnectReason = e.message ?: "Receive loop failed"
            disconnectCause = e
        } finally {
            if (activeSession.compareAndSet(session, null)) {
                withContext(NonCancellable) {
                    teardownSession(session, disconnectReason, disconnectCause, fromReader = true)
                }
            }
        }
    }

    private suspend fun reportTransportFailure(session: ActiveSession, reason: String, cause: Throwable) {
        if (activeSession.compareAndSet(session, null)) {
            val callerJob = currentCoroutineContext()[Job]
            withContext(NonCancellable) {
                teardownSession(session, reason, cause, callerJob = callerJob)
            }
        }
    }

    private suspend fun teardownSession(
        session: ActiveSession,
        reason: String,
        cause: Throwable?,
        kickInfo: KickInfo? = null,
        reconnectable: Boolean = true,
        fromReader: Boolean = false,
        callerJob: Job? = null,
    ) {
        val terminal = session.terminalDisconnectOrNull()
        val finalReason = terminal?.reason ?: reason
        val finalCause = terminal?.cause ?: cause
        val finalKickInfo = terminal?.kickInfo ?: kickInfo
        val finalReconnectable = terminal?.reconnectable ?: reconnectable

        val error = IOException(finalReason, finalCause)
        session.abort(error)
        session.stopHeartbeat(join = false)
        session.pending.failAll(error)
        if (!fromReader) {
            val reader = session.readerJob
            if (reader != null) {
                if (reader === callerJob || reader === currentCoroutineContext()[Job]) {
                    reader.cancel()
                } else {
                    reader.cancelAndJoin()
                }
            }
        }
        try {
            withTimeout(5_000L.milliseconds) {
                session.socket.socketContext.join()
            }
        } catch (_: Throwable) {
            // Best-effort wait for socket teardown.
        } finally {
            session.selectorManager.close()
        }
        if (session.markDisconnectReported()) {
            onDisconnect(finalReason, finalCause, finalKickInfo, finalReconnectable)
        }
    }

    private class ConnectAttempt(
        val generation: Long,
    ) {
        private val cancelCause = atomic<CancellationException?>(null)
        private val job = atomic<Job?>(null)
        private val openedSocket = atomic<Socket?>(null)
        val completion: CompletableDeferred<Unit> = CompletableDeferred()

        fun checkActive() {
            cancelCause.value?.let { throw it }
        }

        fun bind(target: Job) {
            job.value = target
            cancelCause.value?.let { target.cancel(it) }
        }

        fun cancel(cause: CancellationException) {
            if (cancelCause.compareAndSet(null, cause)) {
                job.value?.cancel(cause)
            }
        }

        fun recordSocket(socket: Socket) {
            openedSocket.value = socket
        }

        fun closeOpenedSocket() {
            openedSocket.getAndSet(null)?.close()
        }
    }

    private data class TerminalDisconnect(
        val reason: String,
        val cause: Throwable?,
        val kickInfo: KickInfo?,
        val reconnectable: Boolean,
    )

    private class ActiveSession(
        val socket: Socket,
        val selectorManager: SelectorManager,
    ) {
        private val input = socket.openReadChannel()
        private val output = socket.openWriteChannel(autoFlush = true)
        private val writeMutex = Mutex()
        private val heartbeatMutex = Mutex()
        private var heartbeatJob: Job? = null
        private val failure = atomic<Throwable?>(null)
        private val disconnectReported = atomic(false)
        private val terminalDisconnect = atomic<TerminalDisconnect?>(null)
        private val readerJobRef = atomic<Job?>(null)

        var readerJob: Job?
            get() = readerJobRef.value
            set(value) {
                readerJobRef.value = value
            }
        val pending = PendingRequests()
        val recentPushSequences = RecentPushSequenceCache(2048)

        val isDisconnected: Boolean
            get() = failure.value != null

        val isTerminating: Boolean
            get() = terminalDisconnect.value != null

        fun markDisconnectReported(): Boolean = disconnectReported.compareAndSet(false, true)

        fun markTerminalDisconnect(info: TerminalDisconnect): Boolean =
            terminalDisconnect.compareAndSet(null, info)

        fun terminalDisconnectOrNull(): TerminalDisconnect? = terminalDisconnect.value

        suspend fun readFrame(): ByteArray {
            val packetLength = input.readByteArray(4).readUInt32BE(0)
            if (packetLength < 4L || packetLength > Int.MAX_VALUE.toLong()) {
                throw IOException("Invalid SSO frame length: $packetLength")
            }
            return input.readByteArray(packetLength.toInt() - 4)
        }

        suspend fun request(sequence: Int, packet: Buffer, onSent: () -> Unit): SsoResponse {
            val response = pending.register(sequence)
            try {
                writeMutex.withLock {
                    failure.value?.let { throw IOException("Connection closed", it) }
                    try {
                        output.writePacket(packet)
                    } catch (e: Throwable) {
                        abort(e)
                        throw e
                    }
                }
                onSent()
                return response.await()
            } finally {
                withContext(NonCancellable) {
                    pending.remove(sequence, response)
                }
            }
        }

        suspend fun startHeartbeat(scope: CoroutineScope, block: suspend CoroutineScope.() -> Unit) {
            heartbeatMutex.withLock {
                failure.value?.let { throw IOException("Connection closed", it) }
                if (heartbeatJob?.isActive == true) return
                heartbeatJob = scope.launch(block = block)
            }
        }

        suspend fun stopHeartbeat(join: Boolean = true) {
            val currentJob = currentCoroutineContext()[Job]
            val jobToJoin = heartbeatMutex.withLock {
                val job = heartbeatJob
                heartbeatJob = null
                if (job != null) {
                    job.cancel()
                    if (join && job !== currentJob) job else null
                } else {
                    null
                }
            }
            jobToJoin?.join()
        }

        fun abort(cause: Throwable): Boolean {
            if (!failure.compareAndSet(null, cause)) return false
            try {
                input.cancel(cause)
            } finally {
                try {
                    output.cancel(cause)
                } finally {
                    socket.close()
                }
            }
            return true
        }
    }

    private class PendingRequests {
        private val mutex = Mutex()
        private val requests = mutableMapOf<Int, CompletableDeferred<SsoResponse>>()
        private var failure: Throwable? = null

        suspend fun register(sequence: Int): CompletableDeferred<SsoResponse> = mutex.withLock {
            failure?.let { throw it }
            check(sequence !in requests) { "Duplicate SSO request sequence: $sequence" }
            CompletableDeferred<SsoResponse>().also { requests[sequence] = it }
        }

        suspend fun remove(sequence: Int, response: CompletableDeferred<SsoResponse>) {
            mutex.withLock {
                if (requests[sequence] === response) requests.remove(sequence)
            }
            response.cancel()
        }

        suspend fun complete(response: SsoResponse): Boolean {
            val deferred = mutex.withLock { requests.remove(response.sequence) } ?: return false
            deferred.complete(response)
            return true
        }

        suspend fun failAll(cause: Throwable) {
            val abandoned = mutex.withLock {
                failure = cause
                requests.values.toList().also { requests.clear() }
            }
            abandoned.forEach { it.completeExceptionally(cause) }
        }

        suspend fun size(): Int = mutex.withLock { requests.size }
    }

    private object ReceiveLoopMarkerKey : CoroutineContext.Key<ReceiveLoopMarker>

    private object ReceiveLoopMarker : AbstractCoroutineContextElement(ReceiveLoopMarkerKey)

    private companion object {
        val SLOW_PUSH_WARN_THRESHOLD = 500.milliseconds
    }

    private class RecentPushSequenceCache(private val capacity: Int) {
        private val queue = ArrayDeque<Int>(capacity)
        private val seen = mutableSetOf<Int>()

        fun isDuplicate(sequence: Int): Boolean {
            if (!seen.add(sequence)) return true
            queue.addLast(sequence)
            if (queue.size > capacity) seen.remove(queue.removeFirst())
            return false
        }
    }
}
