package org.ntqqrev.acidify.internal.context

import kotlinx.io.Buffer
import kotlinx.io.Sink
import kotlinx.io.readByteArray
import org.ntqqrev.acidify.internal.crypto.tea.TEA
import org.ntqqrev.acidify.internal.proto.system.SsoReservedFields
import org.ntqqrev.acidify.internal.proto.system.SsoSecureInfo
import org.ntqqrev.acidify.internal.service.EncryptType
import org.ntqqrev.acidify.internal.service.RequestType
import org.ntqqrev.acidify.internal.util.*
import org.ntqqrev.acidify.model.SsoResponse

internal data class PacketParameters(
    val uin: Long,
    val uid: String,
    val subAppId: Int,
    val currentVersion: String,
    val d2: ByteArray,
    val d2Key: ByteArray,
    val a2: ByteArray,
    val guid: ByteArray,
    val ntCoreVersion: Int?,
)

internal data class PacketRequest(
    val command: String,
    val sequence: Int,
    val payload: ByteArray,
    val ssoReservedMsgType: Int,
    val requestType: RequestType,
    val encryptType: EncryptType,
    val ssoSecureInfo: SsoSecureInfo?,
)

internal object SsoCodec {
    private const val MAX_SSO_DECOMPRESSED_BYTES: Int = 32 * 1024 * 1024

    private val buildSsoFixedBytes = byteArrayOf(
        0x02, 0x00, 0x00, 0x00,
        0x00, 0x00, 0x00, 0x00,
        0x00, 0x00, 0x00, 0x00,
    )

    fun encode(parameters: PacketParameters, request: PacketRequest): Buffer = when (request.requestType) {
        RequestType.D2Auth -> parameters.buildProtocol12(request)
        RequestType.Simple -> parameters.buildProtocol13(request)
    }

    fun decode(packet: ByteArray, d2Key: ByteArray): SsoResponse {
        val rawReader = packet.reader()
        val protocol = rawReader.readUInt()
        val authFlag = rawReader.readByte()
        rawReader.readByte()
        rawReader.readPrefixedString(Prefix.UINT_32 or Prefix.INCLUDE_PREFIX)
        if (protocol != 12u && protocol != 13u) {
            throw IllegalStateException("Unrecognized SSO protocol: $protocol")
        }
        val encrypted = rawReader.readByteArray()
        val decrypted = when (authFlag) {
            EncryptType.None.underlying -> encrypted
            EncryptType.WithD2Key.underlying -> TEA.decrypt(encrypted, d2Key)
            EncryptType.WithEmptyKey.underlying -> TEA.decrypt(encrypted, ByteArray(16))
            else -> throw IllegalStateException("Unrecognized SSO auth flag: $authFlag")
        }

        val reader = decrypted.reader()
        reader.readUInt()
        val sequence = reader.readUInt()
        val retCode = reader.readInt()
        val extra = reader.readPrefixedString(Prefix.UINT_32 or Prefix.INCLUDE_PREFIX)
        val command = reader.readPrefixedString(Prefix.UINT_32 or Prefix.INCLUDE_PREFIX)
        reader.readPrefixedBytes(Prefix.UINT_32 or Prefix.INCLUDE_PREFIX)
        val isCompressed = reader.readInt() == 1
        reader.readPrefixedBytes(Prefix.UINT_32)
        var payload = reader.readPrefixedBytes(Prefix.UINT_32 or Prefix.INCLUDE_PREFIX)

        if (isCompressed) {
            payload = zlibInflateBounded(payload, maxBytes = MAX_SSO_DECOMPRESSED_BYTES)
        }

        return if (retCode == 0) {
            SsoResponse(retCode, command, payload, sequence.toInt())
        } else {
            SsoResponse(retCode, command, payload, sequence.toInt(), extra)
        }
    }

    private fun PacketParameters.buildSsoReserved(
        msgType: Int,
        secureInfo: SsoSecureInfo?,
    ): ByteArray = SsoReservedFields(
        trace = generateTrace(),
        uid = uid,
        msgType = msgType,
        secureInfo = secureInfo,
        ntCoreVersion = ntCoreVersion,
    ).pbEncode()

    private fun PacketParameters.buildProtocol12(request: PacketRequest): Buffer = Buffer().apply {
        barrier(Prefix.UINT_32 or Prefix.INCLUDE_PREFIX) {
            writeInt(12)
            writeByte(request.encryptType.underlying)
            writeBytes(
                when (request.encryptType) {
                    EncryptType.WithD2Key -> d2
                    else -> ByteArray(0)
                },
                Prefix.UINT_32 or Prefix.INCLUDE_PREFIX,
            )
            writeByte(0)
            writeString(uin.toString(), Prefix.UINT_32 or Prefix.INCLUDE_PREFIX)
            val sso = Buffer().apply {
                barrier(Prefix.UINT_32 or Prefix.INCLUDE_PREFIX) {
                    writeInt(request.sequence)
                    writeInt(subAppId)
                    writeInt(2052)
                    writeBytes(buildSsoFixedBytes)
                    writeBytes(a2, Prefix.UINT_32 or Prefix.INCLUDE_PREFIX)
                    writeString(request.command, Prefix.UINT_32 or Prefix.INCLUDE_PREFIX)
                    writeBytes(ByteArray(0), Prefix.UINT_32 or Prefix.INCLUDE_PREFIX)
                    writeString(guid.toHexString(), Prefix.UINT_32 or Prefix.INCLUDE_PREFIX)
                    writeBytes(ByteArray(0), Prefix.UINT_32 or Prefix.INCLUDE_PREFIX)
                    writeString(currentVersion, Prefix.UINT_16 or Prefix.INCLUDE_PREFIX)
                    writeBytes(
                        buildSsoReserved(request.ssoReservedMsgType, request.ssoSecureInfo),
                        Prefix.UINT_32 or Prefix.INCLUDE_PREFIX,
                    )
                }
                writeBytes(request.payload, Prefix.UINT_32 or Prefix.INCLUDE_PREFIX)
            }
            writeEncrypted(sso, request.encryptType, d2Key)
        }
    }

    private fun PacketParameters.buildProtocol13(request: PacketRequest): Buffer = Buffer().apply {
        barrier(Prefix.UINT_32 or Prefix.INCLUDE_PREFIX) {
            writeInt(13)
            writeByte(request.encryptType.underlying)
            writeInt(request.sequence)
            writeByte(0)
            writeString(uin.toString(), Prefix.UINT_32 or Prefix.INCLUDE_PREFIX)
            val sso = Buffer().apply {
                barrier(Prefix.UINT_32 or Prefix.INCLUDE_PREFIX) {
                    writeString(request.command, Prefix.UINT_32 or Prefix.INCLUDE_PREFIX)
                    writeInt(4)
                    writeBytes(
                        buildSsoReserved(request.ssoReservedMsgType, request.ssoSecureInfo),
                        Prefix.UINT_32 or Prefix.INCLUDE_PREFIX,
                    )
                }
                writeBytes(request.payload, Prefix.UINT_32 or Prefix.INCLUDE_PREFIX)
            }
            writeEncrypted(sso, request.encryptType, d2Key)
        }
    }

    private fun Sink.writeEncrypted(sso: Buffer, encryptType: EncryptType, d2Key: ByteArray) {
        when (encryptType) {
            EncryptType.None -> transferFrom(sso)
            EncryptType.WithD2Key -> writeBytes(TEA.encrypt(sso.readByteArray(), d2Key))
            EncryptType.WithEmptyKey -> writeBytes(TEA.encrypt(sso.readByteArray(), ByteArray(16)))
        }
    }
}
