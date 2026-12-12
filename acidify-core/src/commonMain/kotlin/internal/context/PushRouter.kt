package org.ntqqrev.acidify.internal.context

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.ntqqrev.acidify.EventBufferConfig
import org.ntqqrev.acidify.model.RawSsoPush

internal typealias InternalPushHandler = suspend (RawSsoPush) -> Unit

/**
 * Routes incoming SSO pushes directly to internal protocol handlers (such as RegisterProxy InfoSync)
 * before forwarding remaining pushes to the user-facing stream, preventing internal sync fragments
 * from being dropped by user event backpressure.
 */
internal class PushRouter(
    eventBuffer: EventBufferConfig,
) {
    private val mutex = Mutex()
    private val internalHandlers = mutableMapOf<String, InternalPushHandler>()

    private val rawPushFlowMut = MutableSharedFlow<RawSsoPush>(
        extraBufferCapacity = eventBuffer.extraCapacity,
        onBufferOverflow = eventBuffer.onOverflow,
    )

    val rawPushes: SharedFlow<RawSsoPush>
        get() = rawPushFlowMut

    suspend fun registerInternal(cmd: String, handler: InternalPushHandler) {
        mutex.withLock {
            internalHandlers[cmd] = handler
        }
    }

    suspend fun dispatch(push: RawSsoPush): Boolean {
        val handler = mutex.withLock { internalHandlers[push.command] }
        if (handler != null) {
            handler(push)
            return true
        }
        rawPushFlowMut.emit(push)
        return false
    }
}
