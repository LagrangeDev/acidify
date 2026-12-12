package org.ntqqrev.acidify.internal.context

import org.ntqqrev.acidify.ProtocolCapabilities
import org.ntqqrev.acidify.model.AppInfo
import org.ntqqrev.acidify.model.SessionStore
import org.ntqqrev.acidify.spi.SignResult

/**
 * Encapsulates all post-authentication protocol differences between PC (Lagrange) and
 * Android / Harmony (Kurome) so transport, ticket, and service layers remain protocol-agnostic.
 */
internal interface ProtocolDriver {
    val appInfo: AppInfo
    val session: SessionStore
    val capabilities: ProtocolCapabilities

    val ntCoreVersion: Int?
    val defaultSsoReservedMsgType: Int

    suspend fun sign(cmd: String, seq: Int, payload: ByteArray): SignResult?
    suspend fun sendOnline()
    suspend fun fetchClientKey(): String
    fun fallbackSKey(): String?
}
