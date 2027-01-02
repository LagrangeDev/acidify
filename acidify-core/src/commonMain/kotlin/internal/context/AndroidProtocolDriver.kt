package org.ntqqrev.acidify.internal.context

import org.ntqqrev.acidify.ProtocolCapabilities
import org.ntqqrev.acidify.internal.proto.system.DeviceInfo
import org.ntqqrev.acidify.model.AndroidAppInfo
import org.ntqqrev.acidify.model.AndroidSessionStore
import org.ntqqrev.acidify.spi.AndroidSignProvider
import org.ntqqrev.acidify.spi.SignRequest
import org.ntqqrev.acidify.spi.SignResult
import org.ntqqrev.acidify.spi.androidSignRequiredCommands

internal class AndroidProtocolDriver(
    override val appInfo: AndroidAppInfo,
    override val session: AndroidSessionStore,
    val signProvider: AndroidSignProvider,
) : ProtocolDriver {
    override val capabilities: ProtocolCapabilities = ProtocolCapabilities(
        kind = appInfo.protocolKind,
        supportsQrLogin = false,
        supportsPasswordLogin = true,
        supportsEasyLogin = false,
        supportsInfoSync = true,
    )

    override val ntCoreVersion: Int = 100
    override val defaultSsoReservedMsgType: Int = 32

    override val ntLoginDeviceType: String
        get() = appInfo.os.uppercase()

    override val ntLoginPlatform: Int
        get() = when (appInfo.os.lowercase()) {
            "android" -> 2
            "harmony" -> 8
            else -> 0
        }

    override val ntLoginVersion: String
        get() = appInfo.ptVersion

    override val ntLoginSessionTicket: ByteArray?
        get() = session.state.keyExchangeSession?.sessionTicket

    override val ntLoginSessionKey: ByteArray?
        get() = session.state.keyExchangeSession?.sessionKey

    override var ntLoginCookie: String?
        get() = session.state.cookie
        set(value) {
            session.state.cookie = value
        }

    override fun buildDeviceInfo(): DeviceInfo = DeviceInfo(
        devName = session.deviceName,
        devType = appInfo.kernel,
        osVer = "Android 12.0",
        vendorOsName = appInfo.vendorOs,
    )

    override suspend fun sign(cmd: String, seq: Int, payload: ByteArray): SignResult? {
        if (cmd !in androidSignRequiredCommands) return null
        return signProvider.sign(
            SignRequest(
                uin = session.uin,
                cmd = cmd,
                seq = seq,
                payload = payload,
                guid = session.guid,
                version = appInfo.ptVersion,
                qua = appInfo.qua,
            ),
        )
    }

    override fun fallbackSKey(): String? =
        session.wloginSigs.sKey.takeIf { it.isNotEmpty() }?.decodeToString()
}
