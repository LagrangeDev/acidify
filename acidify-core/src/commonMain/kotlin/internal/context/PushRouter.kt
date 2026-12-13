@file:OptIn(UnsafeAcidifyApi::class)

package org.ntqqrev.acidify.internal.context

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.ntqqrev.acidify.UnsafeAcidifyApi
import org.ntqqrev.acidify.model.RawSsoPacket

internal typealias InternalPushHandler = suspend (RawSsoPacket.Push) -> Unit

/**
 * Routes incoming SSO pushes directly to internal protocol handlers (such as RegisterProxy InfoSync)
 * before forwarding remaining pushes to event decoding, preventing internal sync fragments from
 * hitting the user event buffer.
 */
internal class PushRouter {
    private val mutex = Mutex()
    private val internalHandlers = mutableMapOf<String, InternalPushHandler>()

    suspend fun registerInternal(cmd: String, handler: InternalPushHandler) {
        mutex.withLock {
            internalHandlers[cmd] = handler
        }
    }

    suspend fun dispatch(push: RawSsoPacket.Push): Boolean {
        val handler = mutex.withLock { internalHandlers[push.command] }
        if (handler != null) {
            handler(push)
            return true
        }
        return false
    }
}
