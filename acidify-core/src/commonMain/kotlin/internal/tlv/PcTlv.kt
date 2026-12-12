package org.ntqqrev.acidify.internal.tlv

import kotlinx.io.*
import org.ntqqrev.acidify.internal.crypto.tea.TEA
import org.ntqqrev.acidify.internal.util.Prefix
import org.ntqqrev.acidify.internal.util.writeBytes
import org.ntqqrev.acidify.internal.util.writeString
import org.ntqqrev.acidify.model.PcAppInfo
import org.ntqqrev.acidify.model.PcSessionStore

internal class PcTlv(
    private val appInfo: PcAppInfo,
    private val session: PcSessionStore,
) : TlvBuilder() {
    fun tlv18() = writeTlv(0x18u) {
        writeUShort(0u)
        writeUInt(5u)
        writeUInt(0u)
        writeUInt(8001u)
        writeUInt(session.uin.toUInt())
        writeUShort(0u)
        writeUShort(0u)
    }

    fun tlv100() = writeTlv(0x100u) {
        writeUShort(0u)
        writeUInt(5u)
        writeInt(appInfo.appId)
        writeInt(appInfo.subAppId)
        writeInt(appInfo.appClientVersion)
        writeInt(appInfo.mainSigMap)
    }

    fun tlv106A2() = writeTlv(0x106u) {
        writeBytes(session.encryptedA1)
    }

    fun tlv107() = writeTlv(0x107u) {
        writeUShort(1u)
        writeUByte(0x0du)
        writeUShort(0u)
        writeUByte(1u)
    }

    fun tlv116() = writeTlv(0x116u) {
        writeUByte(0u)
        writeUInt(12058620u)
        writeInt(appInfo.subSigMap)
        writeUByte(0u)
    }

    fun tlv124() = writeTlv(0x124u) {
        writeBytes(ByteArray(12))
    }

    fun tlv128() = writeTlv(0x128u) {
        writeUShort(0u)
        writeUByte(0u)
        writeUByte(0u)
        writeUByte(0u)
        writeUInt(0u)
        writeString(appInfo.os, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        writeBytes(session.guid, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        writeString("", Prefix.UINT_16 or Prefix.LENGTH_ONLY)
    }

    fun tlv141() = writeTlv(0x141u) {
        writeString("Unknown", Prefix.UINT_32 or Prefix.LENGTH_ONLY)
        writeUInt(0u)
    }

    fun tlv142() = writeTlv(0x142u) {
        writeUShort(0u)
        writeString(appInfo.packageName, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
    }

    fun tlv144() = writeTlv(0x144u) {
        val tlvPack = PcTlv(appInfo, session).apply {
            tlv16e()
            tlv147()
            tlv128()
            tlv124()
        }
        writeBytes(TEA.encrypt(tlvPack.build().readByteArray(), session.tgtgt))
    }

    fun tlv145() = writeTlv(0x145u) {
        writeBytes(session.guid)
    }

    fun tlv147() = writeTlv(0x147u) {
        writeInt(appInfo.appId)
        writeString(appInfo.ptVersion, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        writeString(appInfo.packageName, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
    }

    fun tlv166() = writeTlv(0x166u) {
        writeUByte(5u)
    }

    fun tlv16a() = writeTlv(0x16au) {
        writeBytes(session.noPicSig)
    }

    fun tlv16e() = writeTlv(0x16eu) {
        writeString(session.deviceName)
    }

    fun tlv177() = writeTlv(0x177u) {
        writeUByte(1u)
        writeUInt(0u)
        writeString(appInfo.wtLoginSdk, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
    }

    fun tlv191() = writeTlv(0x191u) {
        writeUByte(0u)
    }

    fun tlv318() = writeTlv(0x318u) {}

    fun tlv521() = writeTlv(0x521u) {
        writeUInt(0x13u)
        writeString("basicim", Prefix.UINT_16 or Prefix.LENGTH_ONLY)
    }
}

internal inline fun buildPcTlv(
    appInfo: PcAppInfo,
    session: PcSessionStore,
    block: PcTlv.() -> Unit,
): Buffer = PcTlv(appInfo, session).apply(block).build()
