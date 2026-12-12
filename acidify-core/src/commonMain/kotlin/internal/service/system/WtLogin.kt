package org.ntqqrev.acidify.internal.service.system

import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import kotlinx.io.writeULong
import kotlinx.io.writeUInt
import kotlinx.io.writeUShort
import org.ntqqrev.acidify.api.QrCodeStatus
import org.ntqqrev.acidify.exception.UnstableNetworkException
import org.ntqqrev.acidify.exception.WtLoginException
import org.ntqqrev.acidify.internal.crypto.ecdh.Ecdh
import org.ntqqrev.acidify.internal.crypto.pow.POW
import org.ntqqrev.acidify.internal.crypto.tea.TEA
import org.ntqqrev.acidify.internal.proto.login.AndroidTlvBody543
import org.ntqqrev.acidify.internal.proto.login.TlvBody543
import org.ntqqrev.acidify.internal.proto.login.TlvQRCodeBodyD1Resp
import org.ntqqrev.acidify.internal.service.EncryptType
import org.ntqqrev.acidify.internal.service.Service
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.tlv.buildAndroidTlv
import org.ntqqrev.acidify.internal.tlv.buildPcQrCodeTlv
import org.ntqqrev.acidify.internal.tlv.buildPcTlv
import org.ntqqrev.acidify.internal.util.Prefix
import org.ntqqrev.acidify.internal.util.barrier
import org.ntqqrev.acidify.internal.util.parseTlv
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.readTlv
import org.ntqqrev.acidify.internal.util.reader
import org.ntqqrev.acidify.internal.util.writeBytes
import org.ntqqrev.acidify.model.AndroidAppInfo
import org.ntqqrev.acidify.model.AndroidSessionStore
import org.ntqqrev.acidify.model.PcAppInfo
import org.ntqqrev.acidify.model.PcSessionStore
import kotlin.random.Random
import kotlin.time.Clock

internal abstract class WtLogin<T, R>(
    cmdSuffix: String,
    val wtLoginSubCmd: Short,
) : Service<T, R>("wtlogin.$cmdSuffix") {
    private val secp192k1BobPublicKey =
        "04928D8850673088B343264E0C6BACB8496D697799F37211DEB25BB73906CB089FEA9639B4E0260498B51A992D50813DA8".hexToByteArray()
    private val secp192k1 = Ecdh.generateKeyPair(Ecdh.Secp192K1)
    private val shareKey = Ecdh.keyExchange(secp192k1, secp192k1BobPublicKey, true)

    override val ssoEncryptType: EncryptType = EncryptType.WithEmptyKey

    override fun build(ctx: ServiceContext, payload: T): ByteArray {
        val encrypted = TEA.encrypt(buildWtLoginPayload(ctx, payload), shareKey)
        val packet = Buffer()
        packet.writeByte(2)
        packet.barrier(Prefix.UINT_16 or Prefix.INCLUDE_PREFIX, 1) {
            writeShort(8001)
            writeShort(wtLoginSubCmd)
            writeShort(0) // sequence
            writeUInt(ctx.uin.toUInt())
            writeByte(3) // extVer
            writeByte(135.toByte()) // cmdVer
            writeInt(0)
            writeByte(19) // pubId
            writeShort(0) // insId
            writeUShort(ctx.appInfo.appClientVersion.toUShort())
            writeInt(0) // retryTime
            // encrypt head
            writeByte(1)
            writeByte(1)
            writeBytes(Random.nextBytes(16))
            writeUShort(0x102u)
            writeBytes(secp192k1.packPublic(true), Prefix.UINT_16 or Prefix.LENGTH_ONLY)
            writeBytes(encrypted)
            writeByte(3)
        }
        return packet.readByteArray()
    }

    override fun parse(ctx: ServiceContext, payload: ByteArray): R {
        val reader = payload.reader()
        val header = reader.readByte()
        if (header != 0x02.toByte()) throw IllegalStateException("Invalid WtLogin header")
        reader.skip(15)
        val encrypted = reader.readByteArray(reader.remaining - 1)
        val decrypted = TEA.decrypt(encrypted, shareKey)
        if (reader.readByte() != 0x03.toByte()) throw IllegalStateException("WtLogin packet end not found")
        return parseWtLoginPayload(ctx, decrypted)
    }

    abstract fun buildWtLoginPayload(ctx: ServiceContext, payload: T): ByteArray
    abstract fun parseWtLoginPayload(ctx: ServiceContext, wtLogin: ByteArray): R

    abstract class TransEmp<T, R>(val transEmpSubCmd: Short) : WtLogin<T, R>("trans_emp", 2066) {
        override fun buildWtLoginPayload(ctx: ServiceContext, payload: T): ByteArray {
            val tlvPack = buildCode2DPayload(ctx, payload)
            val requestBody = Buffer().apply {
                writeInt(Clock.System.now().epochSeconds.toInt())
                writeByte(0x2)
                writeShort((43 + tlvPack.size + 1).toShort())
                writeShort(transEmpSubCmd)
                writeBytes(ByteArray(21))
                writeByte(0x3)
                writeShort(0x0)
                writeShort(0x32)
                writeInt(0)
                writeLong(0)
                writeBytes(tlvPack)
                writeByte(0x3)
            }
            val packet = Buffer().apply {
                writeByte(0x0)
                writeShort(requestBody.size.toShort())
                writeInt(ctx.appInfo.appId)
                writeInt(0x72)
                writeBytes(ByteArray(0), Prefix.UINT_16 or Prefix.LENGTH_ONLY)
                writeBytes(ByteArray(0), Prefix.UINT_8 or Prefix.LENGTH_ONLY)
                transferFrom(requestBody)
            }
            return packet.readByteArray()
        }

        override fun parseWtLoginPayload(ctx: ServiceContext, wtLogin: ByteArray): R {
            val reader = wtLogin.reader()
            reader.readUInt()
            reader.discard(4)
            reader.readUShort()
            reader.discard(40)
            reader.readUInt()
            return parseCode2DPayload(ctx, reader.readByteArray(reader.remaining))
        }

        abstract fun buildCode2DPayload(ctx: ServiceContext, payload: T): ByteArray
        abstract fun parseCode2DPayload(ctx: ServiceContext, code2D: ByteArray): R

        object FetchQRCode : TransEmp<FetchQRCode.Req, FetchQRCode.Result>(0x31) {
            class Req(val unusualSig: ByteArray? = null)

            class Result(
                val qrSig: ByteArray,
                val qrCodeUrl: String,
                val qrCodeString: String,
                val qrCodePng: ByteArray,
            )

            override fun buildCode2DPayload(ctx: ServiceContext, payload: Req): ByteArray {
                val appInfo = ctx.appInfo as PcAppInfo
                val session = ctx.session as PcSessionStore
                return Buffer().apply {
                    writeUShort(0u)
                    writeUInt(appInfo.appId.toUInt())
                    writeULong(0u)
                    writeBytes(ByteArray(0))
                    writeByte(0)
                    writeBytes(ByteArray(0), Prefix.UINT_16 or Prefix.LENGTH_ONLY)
                    transferFrom(
                        buildPcQrCodeTlv(appInfo, session) {
                            payload.unusualSig?.let(::tlv11)
                            tlv16()
                            tlv1b()
                            tlv1d()
                            tlv33()
                            tlv35()
                            tlv66()
                            tlvD1()
                        },
                    )
                }.readByteArray()
            }

            override fun parseCode2DPayload(ctx: ServiceContext, code2D: ByteArray): Result {
                val reader = code2D.reader()
                reader.discard(1)
                val sig = reader.readPrefixedBytes(Prefix.UINT_16 or Prefix.LENGTH_ONLY)
                val tlv = reader.readTlv()
                val respD1Body = tlv[0xD1u]!!.pbDecode<TlvQRCodeBodyD1Resp>()
                return Result(
                    qrSig = sig,
                    qrCodeUrl = respD1Body.qrCodeUrl,
                    qrCodeString = respD1Body.qrCodeString,
                    qrCodePng = tlv[0x17u]!!,
                )
            }
        }

        object QueryQRCodeState : TransEmp<ByteArray, QueryQRCodeState.Result>(0x12) {
            sealed class Result(val status: QrCodeStatus) {
                class Confirmed(
                    val uin: Long,
                    val tgtgt: ByteArray,
                    val encryptedA1: ByteArray,
                    val noPicSig: ByteArray,
                ) : Result(QrCodeStatus.CONFIRMED)

                class Other(status: QrCodeStatus) : Result(status)
            }

            override fun buildCode2DPayload(ctx: ServiceContext, payload: ByteArray): ByteArray = Buffer().apply {
                writeUShort(0u)
                writeUInt(ctx.appInfo.appId.toUInt())
                writeBytes(payload, Prefix.UINT_16 or Prefix.LENGTH_ONLY)
                writeULong(0u)
                writeByte(0)
                writeBytes(ByteArray(0), Prefix.UINT_16 or Prefix.LENGTH_ONLY)
                writeUShort(0u)
            }.readByteArray()

            override fun parseCode2DPayload(ctx: ServiceContext, code2D: ByteArray): Result {
                val reader = code2D.reader()
                val status = QrCodeStatus.fromByte(reader.readByte())
                return if (status == QrCodeStatus.CONFIRMED) {
                    reader.discard(4)
                    val uin = reader.readUInt().toLong()
                    reader.discard(4)
                    val tlv = reader.readTlv()
                    Result.Confirmed(
                        uin = uin,
                        tgtgt = tlv[0x1eu]!!,
                        encryptedA1 = tlv[0x18u]!!,
                        noPicSig = tlv[0x19u]!!,
                    )
                } else {
                    Result.Other(status)
                }
            }
        }
    }

    abstract class Login<T, R>(val internalCmd: Short) : WtLogin<T, R>("login", 2064) {
        override fun buildWtLoginPayload(ctx: ServiceContext, payload: T): ByteArray {
            val tlvPack = buildLoginTlv(ctx, payload)
            return Buffer().apply {
                writeUShort(internalCmd.toUShort())
                transferFrom(tlvPack)
            }.readByteArray()
        }

        override fun parseWtLoginPayload(ctx: ServiceContext, wtLogin: ByteArray): R {
            val reader = wtLogin.reader()
            reader.readUShort()
            val state = reader.readUByte()
            val tlvPack = reader.readTlv()
            return parseLoginTlv(ctx, state, tlvPack)
        }

        abstract fun buildLoginTlv(ctx: ServiceContext, payload: T): Buffer
        abstract fun parseLoginTlv(ctx: ServiceContext, state: UByte, tlvPack: Map<UShort, ByteArray>): R
    }

    object PCLogin : Login<Unit, PCLogin.Result>(9) {
        class Result(
            val d2Key: ByteArray,
            val uid: String,
            val a2: ByteArray,
            val d2: ByteArray,
            val encryptedA1: ByteArray,
        )

        override fun buildLoginTlv(ctx: ServiceContext, payload: Unit): Buffer =
            buildPcTlv(ctx.appInfo as PcAppInfo, ctx.session as PcSessionStore) {
                tlv106A2()
                tlv144()
                tlv116()
                tlv142()
                tlv145()
                tlv18()
                tlv141()
                tlv177()
                tlv191()
                tlv100()
                tlv107()
                tlv318()
                tlv16a()
                tlv166()
                tlv521()
            }

        override fun parseLoginTlv(
            ctx: ServiceContext,
            state: UByte,
            tlvPack: Map<UShort, ByteArray>,
        ): Result {
            val session = ctx.session as PcSessionStore
            if (state.toInt() == 0) {
                val tlv119 = tlvPack[0x119u]!!
                val internalTlvPack = TEA.decrypt(tlv119, session.tgtgt).parseTlv()
                return Result(
                    d2Key = internalTlvPack[0x305u]!!,
                    uid = internalTlvPack[0x543u]!!.pbDecode<TlvBody543>().layer1.layer2.uid,
                    a2 = internalTlvPack[0x10Au]!!,
                    d2 = internalTlvPack[0x143u]!!,
                    encryptedA1 = internalTlvPack[0x106u]!!,
                )
            } else {
                val tlv146 = tlvPack[0x146u]!!.reader()
                val code = tlv146.readInt()
                val tag = tlv146.readPrefixedString(Prefix.UINT_16 or Prefix.LENGTH_ONLY)
                val message = tlv146.readPrefixedString(Prefix.UINT_16 or Prefix.LENGTH_ONLY)
                throw WtLoginException(code, tag, message)
            }
        }
    }

    abstract class AndroidLogin<T>(internalCmd: Short) : Login<T, AndroidLogin.Resp>(internalCmd) {
        class Resp(
            val state: UByte,
            val tlvPack: Map<UShort, ByteArray>,
        ) {
            fun readSmsInfo(): Triple<String, String, String> {
                val smsUrl = tlvPack[0x204u]?.decodeToString().orEmpty()
                val tlv178Reader = tlvPack[0x178u]!!.reader()
                val countryCode = tlv178Reader.readPrefixedString(Prefix.UINT_16 or Prefix.LENGTH_ONLY)
                val phone = tlv178Reader.readPrefixedString(Prefix.UINT_16 or Prefix.LENGTH_ONLY)
                return Triple(countryCode, phone, smsUrl)
            }
        }

        override fun parseLoginTlv(
            ctx: ServiceContext,
            state: UByte,
            tlvPack: Map<UShort, ByteArray>,
        ): Resp {
            tlvPack[0x146u]?.let {
                val tlv146 = it.reader()
                val code = tlv146.readInt()
                val tag = tlv146.readPrefixedString(Prefix.UINT_16 or Prefix.LENGTH_ONLY)
                val message = tlv146.readPrefixedString(Prefix.UINT_16 or Prefix.LENGTH_ONLY)
                if (code == 160) {
                    return Resp(state, tlvPack)
                }
                if (code == 237 && 0x543u in tlvPack) {
                    val tlv543 = tlvPack[0x543u]!!.pbDecode<AndroidTlvBody543>()
                    throw UnstableNetworkException(
                        tag = tag,
                        msg = message,
                        manualVerifyUrl = tlv543.buttonInfo.actions.firstNotNullOf { a -> a.url },
                    )
                }
                throw WtLoginException(code, tag, message)
            }
            return Resp(state, tlvPack)
        }

        object Tgtgt : AndroidLogin<Tgtgt.Req>(0x09) {
            class Req(
                val energy: ByteArray,
                val debugXwid: ByteArray,
            )

            override fun buildLoginTlv(ctx: ServiceContext, payload: Req): Buffer =
                buildAndroidTlv(ctx.appInfo as AndroidAppInfo, ctx.session as AndroidSessionStore) {
                    tlv18()
                    tlv1()
                    tlv106Pwd()
                    tlv116()
                    tlv100()
                    tlv107()
                    tlv142()
                    tlv144Report()
                    tlv145()
                    tlv147()
                    tlv154()
                    tlv141()
                    tlv8()
                    tlv511()
                    tlv187()
                    tlv188()
                    tlv191(0x82u)
                    tlv177()
                    tlv516()
                    tlv521()
                    tlv525()
                    tlv544(payload.energy)
                    tlv545()
                    tlv548(POW.generateTlv548())
                    tlv553(payload.debugXwid)
                }
        }

        object SubmitCaptchaTicket : AndroidLogin<SubmitCaptchaTicket.Req>(0x02) {
            class Req(
                val energy: ByteArray,
                val debugXwid: ByteArray,
                val ticket: String,
            )

            override fun buildLoginTlv(ctx: ServiceContext, payload: Req): Buffer {
                val session = ctx.session as AndroidSessionStore
                return buildAndroidTlv(ctx.appInfo as AndroidAppInfo, session) {
                    tlv193(payload.ticket.encodeToByteArray())
                    tlv8()
                    session.state.tlv104?.let { tlv104(it) }
                    tlv116()
                    session.state.tlv547?.let { tlv547(it) }
                    tlv544(payload.energy)
                    tlv553(payload.debugXwid)
                    tlv542()
                }
            }
        }

        object FetchSMSCode : AndroidLogin<FetchSMSCode.Req>(0x08) {
            class Req(val debugXwid: ByteArray)

            override fun buildLoginTlv(ctx: ServiceContext, payload: Req): Buffer {
                val session = ctx.session as AndroidSessionStore
                return buildAndroidTlv(ctx.appInfo as AndroidAppInfo, session) {
                    tlv8()
                    session.state.tlv104?.let { tlv104(it) }
                    tlv116()
                    session.state.tlv174?.let { tlv174(it) }
                    tlv17a()
                    tlv197()
                    tlv553(payload.debugXwid)
                }
            }
        }

        object SubmitSMSCode : AndroidLogin<SubmitSMSCode.Req>(0x07) {
            class Req(
                val energy: ByteArray,
                val debugXwid: ByteArray,
                val smsCode: String,
            )

            override fun buildLoginTlv(ctx: ServiceContext, payload: Req): Buffer {
                val session = ctx.session as AndroidSessionStore
                return buildAndroidTlv(ctx.appInfo as AndroidAppInfo, session) {
                    tlv8()
                    session.state.tlv104?.let { tlv104(it) }
                    tlv116()
                    session.state.tlv174?.let { tlv174(it) }
                    tlv17c(payload.smsCode)
                    tlv401()
                    tlv198()
                    tlv544(payload.energy)
                    tlv553(payload.debugXwid)
                }
            }
        }
    }
}
