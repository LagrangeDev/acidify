package org.ntqqrev.acidify.internal.tlv

import kotlinx.io.*
import org.ntqqrev.acidify.internal.crypto.tea.TEA
import org.ntqqrev.acidify.internal.proto.login.AndroidTlvBody542
import org.ntqqrev.acidify.internal.proto.system.AndroidDeviceReport
import org.ntqqrev.acidify.internal.util.*
import org.ntqqrev.acidify.model.AndroidAppInfo
import org.ntqqrev.acidify.model.AndroidSessionStore
import kotlin.random.Random
import kotlin.time.Clock

internal class AndroidTlv(
    private val appInfo: AndroidAppInfo,
    private val session: AndroidSessionStore,
) : TlvBuilder() {
    fun tlv1() = writeTlv(0x1u) {
        writeUShort(0x0001u)
        writeInt(Random.nextInt())
        writeUInt(session.uin.toUInt())
        writeUInt(Clock.System.now().epochSeconds.toUInt())
        writeUInt(0u)
        writeUShort(0x0000u)
    }

    fun tlv8() = writeTlv(0x8u) {
        writeUShort(0u)
        writeInt(2052)
        writeUShort(0u)
    }

    fun tlv18() = writeTlv(0x18u) {
        writeUShort(0x0001u)
        writeUInt(0x00000600u)
        writeInt(appInfo.appId)
        writeInt(appInfo.appClientVersion)
        writeUInt(session.uin.toUInt())
        writeUShort(0x0000u)
        writeUShort(0x0000u)
    }

    fun tlv100(mainSigMap: UInt = appInfo.sdkInfo.mainSigMap.toUInt()) = writeTlv(0x100u) {
        writeUShort(1u)
        writeInt(appInfo.ssoVersion)
        writeInt(appInfo.appId)
        writeInt(appInfo.subAppId)
        writeInt(appInfo.appClientVersion)
        writeUInt(mainSigMap)
    }

    fun tlv104(verificationToken: ByteArray) = writeTlv(0x104u) {
        writeBytes(verificationToken)
    }

    fun tlv106Pwd(password: String = session.password) = writeTlv(0x106u) {
        val md5 = password.encodeToByteArray().md5()
        val key = Buffer().apply {
            writeBytes(md5)
            writeInt(0)
            writeUInt(session.uin.toUInt())
        }.readByteArray().md5()

        val plain = Buffer().apply {
            writeShort(4)
            writeInt(Random.nextInt())
            writeInt(appInfo.ssoVersion)
            writeInt(appInfo.appId)
            writeInt(appInfo.appClientVersion)
            writeLong(session.uin)
            writeInt(Clock.System.now().epochSeconds.toInt())
            writeInt(0)
            writeByte(1)
            writeBytes(md5)
            writeBytes(session.wloginSigs.tgtgtKey)
            writeInt(0)
            writeByte(1)
            writeBytes(session.guid)
            writeInt(appInfo.subAppId)
            writeInt(1)
            writeString(session.uin.toString(), Prefix.UINT_16 or Prefix.LENGTH_ONLY)
            writeShort(0)
        }.readByteArray()

        writeBytes(TEA.encrypt(plain, key))
    }

    fun tlv106EncryptedA1() = writeTlv(0x106u) {
        writeBytes(session.wloginSigs.a1)
    }

    fun tlv107() = writeTlv(0x107u) {
        writeUShort(0u)
        writeUByte(0u)
        writeUShort(0u)
        writeUByte(1u)
    }

    fun tlv109() = writeTlv(0x109u) {
        writeBytes(session.androidId.encodeToByteArray().md5())
    }

    fun tlv112(qid: String) = writeTlv(0x112u) {
        writeString(qid)
    }

    fun tlv116() = writeTlv(0x116u) {
        writeUByte(0u)
        writeInt(appInfo.sdkInfo.miscBitMap.toInt())
        writeInt(appInfo.sdkInfo.subSigMap.toInt())
        writeUByte(0u)
    }

    fun tlv11b() = writeTlv(0x11bu) {
        writeUByte(2u)
    }

    fun tlv124() = writeTlv(0x124u) {
        writeString("android", Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        writeString("13", Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        writeShort(0x02)
        writeString("", Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        writeString("wifi", Prefix.UINT_32 or Prefix.LENGTH_ONLY)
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
        writeUShort(1u)
        writeString("", Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        writeString("", Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        writeString("wifi", Prefix.UINT_16 or Prefix.LENGTH_ONLY)
    }

    fun tlv142() = writeTlv(0x142u) {
        writeUShort(0u)
        writeString(appInfo.packageName, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
    }

    fun tlv144Report(useA1Key: Boolean = false) = writeTlv(0x144u) {
        val encrypted = AndroidTlv(appInfo, session).apply {
            tlv109()
            tlv52d()
            tlv124()
            tlv128()
            tlv16e()
        }.build().readByteArray().let { nested ->
            TEA.encrypt(
                nested,
                if (useA1Key) session.wloginSigs.a1Key else session.wloginSigs.tgtgtKey,
            )
        }
        writeBytes(encrypted)
    }

    fun tlv145() = writeTlv(0x145u) {
        writeBytes(session.guid)
    }

    fun tlv147() = writeTlv(0x147u) {
        writeInt(appInfo.appId)
        writeString(appInfo.ptVersion, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        writeBytes(appInfo.apkSignatureMd5, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
    }

    fun tlv154() = writeTlv(0x154u) {
        writeInt(0)
    }

    fun tlv166() = writeTlv(0x166u) {
        writeUByte(5u)
    }

    fun tlv16a() = writeTlv(0x16au) {
        writeBytes(session.wloginSigs.noPicSig)
    }

    fun tlv16e() = writeTlv(0x16eu) {
        writeString(session.deviceName)
    }

    fun tlv174(token: ByteArray) = writeTlv(0x174u) {
        writeBytes(token)
    }

    fun tlv177() = writeTlv(0x177u) {
        writeUByte(1u)
        writeInt(0)
        writeString(appInfo.sdkInfo.sdkVersion, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
    }

    fun tlv17a() = writeTlv(0x17au) {
        writeInt(9)
    }

    fun tlv17c(code: String) = writeTlv(0x17cu) {
        writeString(code, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
    }

    fun tlv187() = writeTlv(0x187u) {
        writeBytes(byteArrayOf(0x02, 0x00, 0x00, 0x00, 0x00, 0x00).md5())
    }

    fun tlv188() = writeTlv(0x188u) {
        writeBytes(session.androidId.encodeToByteArray().md5())
    }

    fun tlv191(k: UByte = 0u) = writeTlv(0x191u) {
        writeUByte(k)
    }

    fun tlv193(ticket: ByteArray) = writeTlv(0x193u) {
        writeBytes(ticket)
    }

    fun tlv197() = writeTlv(0x197u) {
        writeUByte(0u)
    }

    fun tlv198() = writeTlv(0x198u) {
        writeUByte(0u)
    }

    fun tlv318() = writeTlv(0x318u) {}

    fun tlv400() = writeTlv(0x400u) {
        val randomKey = Random.nextBytes(16)
        val randSeed = Random.nextBytes(8)
        val plain = Buffer().apply {
            writeShort(1)
            writeLong(session.uin)
            writeBytes(session.guid)
            writeBytes(randomKey)
            writeInt(16)
            writeInt(1)
            writeUInt(Clock.System.now().epochSeconds.toUInt())
            writeBytes(randSeed)
        }.readByteArray()
        writeBytes(TEA.encrypt(plain, session.guid))
    }

    fun tlv401() = writeTlv(0x401u) {
        writeBytes(Random.nextBytes(16))
    }

    fun tlv511() = writeTlv(0x511u) {
        val domains = arrayOf(
            "office.qq.com",
            "qun.qq.com",
            "gamecenter.qq.com",
            "docs.qq.com",
            "mail.qq.com",
            "tim.qq.com",
            "ti.qq.com",
            "vip.qq.com",
            "tenpay.com",
            "qqweb.qq.com",
            "qzone.qq.com",
            "mma.qq.com",
            "game.qq.com",
            "openmobile.qq.com",
            "connect.qq.com",
        )
        writeUShort(domains.size.toUShort())
        domains.forEach { domain ->
            writeUByte(1u)
            writeString(domain, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
        }
    }

    fun tlv516() = writeTlv(0x516u) {
        writeInt(0)
    }

    fun tlv521() = writeTlv(0x521u) {
        writeInt(0)
        writeString("", Prefix.UINT_16 or Prefix.LENGTH_ONLY)
    }

    fun tlv525() = writeTlv(0x525u) {
        writeShort(1)
        writeShort(0x536)
        writeBytes(byteArrayOf(0x02, 0x01, 0x00), Prefix.UINT_16 or Prefix.LENGTH_ONLY)
    }

    fun tlv52d() = writeTlv(0x52du) {
        writeBytes(
            AndroidDeviceReport(
                bootId = "unknown",
                procVersion = "Linux version 4.19.157-perf-g92c089fc2d37 (builder@pangu-build-component-vendor-272092-qncbv-vttl3-61r9m) (clang version 10.0.7 for Android NDK, GNU ld (binutils-2.27-bd24d23f) 2.27.0.20170315) 1 SMP PREEMPT Wed Jun 5 13:27:08 UTC 2024",
                codeName = "REL",
                bootloader = "V816.0.6.0.TKHCNXM",
                fingerprint = "Redmi/alioth/alioth:13/TKQ1.221114.001/V816.0.6.0.TKHCNXM:user/release-keys",
                androidId = session.androidId,
                baseBand = "",
                innerVersion = "V816.0.6.0.TKHCNXM",
            ).pbEncode(),
        )
    }

    fun tlv542() = writeTlv(0x542u) {
        writeBytes(
            AndroidTlvBody542(
                commonInfo = AndroidTlvBody542.ReqCommonInfo(
                    supportDiffPasswdCanVerify = true,
                    passwdErrSupportIdentityVerify = true,
                ),
                field17 = 1,
            ).pbEncode(),
        )
    }

    fun tlv544(energy: ByteArray) = writeTlv(0x544u) {
        writeBytes(energy)
    }

    fun tlv545() = writeTlv(0x545u) {
        writeString(session.qimei)
    }

    fun tlv547(clientPow: ByteArray) = writeTlv(0x547u) {
        writeBytes(clientPow)
    }

    fun tlv548(nativeGetTestData: ByteArray) = writeTlv(0x548u) {
        writeBytes(nativeGetTestData)
    }

    fun tlv553(fekitAttach: ByteArray) = writeTlv(0x553u) {
        writeBytes(fekitAttach)
    }
}

internal inline fun buildAndroidTlv(
    appInfo: AndroidAppInfo,
    session: AndroidSessionStore,
    block: AndroidTlv.() -> Unit,
): Buffer = AndroidTlv(appInfo, session).apply(block).build()
