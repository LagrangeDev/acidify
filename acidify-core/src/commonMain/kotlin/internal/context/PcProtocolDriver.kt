package org.ntqqrev.acidify.internal.context

import org.ntqqrev.acidify.ProtocolCapabilities
import org.ntqqrev.acidify.ProtocolKind
import org.ntqqrev.acidify.internal.proto.system.DeviceInfo
import org.ntqqrev.acidify.model.PcAppInfo
import org.ntqqrev.acidify.model.PcSessionStore
import org.ntqqrev.acidify.spi.SignProvider
import org.ntqqrev.acidify.spi.SignRequest
import org.ntqqrev.acidify.spi.SignResult

internal class PcProtocolDriver(
    override val appInfo: PcAppInfo,
    override val session: PcSessionStore,
    private val signProvider: SignProvider,
) : ProtocolDriver {
    override val capabilities: ProtocolCapabilities = ProtocolCapabilities(
        kind = ProtocolKind.PC,
        supportsQrLogin = true,
        supportsPasswordLogin = false,
        supportsEasyLogin = true,
        supportsInfoSync = true,
    )

    override val ntCoreVersion: Int? = null
    override val defaultSsoReservedMsgType: Int = 0

    override val ntLoginDeviceType: String
        get() = appInfo.os

    override val ntLoginPlatform: Int
        get() = when (appInfo.os.lowercase()) {
            "windows" -> 4
            "mac", "macos" -> 5
            "linux" -> 7
            else -> 0
        }

    override val ntLoginVersion: String
        get() = appInfo.kernel

    override val ntLoginSessionTicket: ByteArray?
        get() = session.keySig

    override val ntLoginSessionKey: ByteArray?
        get() = session.exchangeKey

    override var ntLoginCookie: String?
        get() = session.unusualCookies
        set(value) {
            session.unusualCookies = value
        }

    override fun buildDeviceInfo(): DeviceInfo = DeviceInfo(
        devName = session.deviceName,
        devType = appInfo.kernel,
        osVer = when (appInfo.os) {
            "Windows" -> "Windows 10.0.19042"
            "Mac" -> "macOS 14.4.1"
            "Linux" -> "Ubuntu 22.04.4 LTS"
            else -> ""
        },
        vendorOsName = appInfo.vendorOs,
    )

    override suspend fun sign(cmd: String, seq: Int, payload: ByteArray): SignResult? =
        signProvider.sign(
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

    override fun fallbackSKey(): String? = null
}
