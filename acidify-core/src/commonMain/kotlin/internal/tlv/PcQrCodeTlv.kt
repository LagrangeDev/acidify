package org.ntqqrev.acidify.internal.tlv

import kotlinx.io.Buffer
import kotlinx.io.writeUByte
import kotlinx.io.writeUInt
import kotlinx.io.writeUShort
import org.ntqqrev.acidify.internal.proto.login.TlvQRCodeBodyD1Req
import org.ntqqrev.acidify.internal.util.Prefix
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.internal.util.writeBytes
import org.ntqqrev.acidify.internal.util.writeString
import org.ntqqrev.acidify.model.PcAppInfo
import org.ntqqrev.acidify.model.PcSessionStore

internal class PcQrCodeTlv(
    private val appInfo: PcAppInfo,
    private val session: PcSessionStore,
) : TlvBuilder() {
    fun tlv11(unusualSig: ByteArray) = writeTlv(0x11u) {
        writeBytes(unusualSig)
    }

    fun tlv16() = writeTlv(0x16u) {
        writeUInt(0u)
        writeInt(appInfo.appId)
        writeInt(appInfo.subAppId)
        writeBytes(session.guid)
        writeString(appInfo.packageName, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        writeString(appInfo.ptVersion, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        writeString(appInfo.packageName, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
    }

    fun tlv1b() = writeTlv(0x1bu) {
        writeUInt(0u)
        writeUInt(0u)
        writeUInt(3u)
        writeUInt(4u)
        writeUInt(72u)
        writeUInt(2u)
        writeUInt(2u)
        writeUShort(0u)
    }

    fun tlv1d() = writeTlv(0x1du) {
        writeUByte(1u)
        writeInt(appInfo.mainSigMap)
        writeUInt(0u)
        writeUByte(0u)
    }

    fun tlv33() = writeTlv(0x33u) {
        writeBytes(session.guid)
    }

    fun tlv35() = writeTlv(0x35u) {
        writeInt(appInfo.ssoVersion)
    }

    fun tlv66() = writeTlv(0x66u) {
        writeInt(appInfo.ssoVersion)
    }

    fun tlvD1() = writeTlv(0xd1u) {
        val body = TlvQRCodeBodyD1Req(
            system = TlvQRCodeBodyD1Req.DevInfo(
                os = appInfo.os,
                deviceName = session.deviceName,
            ),
            genInfo = TlvQRCodeBodyD1Req.GenInfo(type = 1),
        ).pbEncode()
        writeBytes(body)
    }
}

internal inline fun buildPcQrCodeTlv(
    appInfo: PcAppInfo,
    session: PcSessionStore,
    block: PcQrCodeTlv.() -> Unit,
): Buffer = PcQrCodeTlv(appInfo, session).apply(block).build()
