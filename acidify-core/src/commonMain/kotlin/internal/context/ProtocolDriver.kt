package org.ntqqrev.acidify.internal.context

import org.ntqqrev.acidify.ProtocolCapabilities
import org.ntqqrev.acidify.internal.proto.system.DeviceInfo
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

    val ntLoginDeviceType: String
    val ntLoginPlatform: Int
    val ntLoginVersion: String
    val ntLoginSessionTicket: ByteArray?
    val ntLoginSessionKey: ByteArray?
    var ntLoginCookie: String?

    fun buildDeviceInfo(): DeviceInfo
    suspend fun sign(cmd: String, seq: Int, payload: ByteArray): SignResult?
    fun fallbackSKey(): String?
}
