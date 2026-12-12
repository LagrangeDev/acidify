package org.ntqqrev.acidify.internal.crypto.ecdh

import org.khronos.webgl.ArrayBufferView
import org.khronos.webgl.Int8Array
import org.khronos.webgl.Uint8Array
import org.ntqqrev.acidify.internal.crypto.hash.MD5

internal external interface NodeEcdh {
    fun generateKeys(): Uint8Array
    fun getPublicKey(encoding: String?, format: String): Uint8Array
    fun getPrivateKey(): Uint8Array
    fun setPrivateKey(privateKey: ArrayBufferView)
    fun computeSecret(otherPublicKey: ArrayBufferView): Uint8Array
}

private val nodeCurveSupported = BooleanArray(EcdhCurve.entries.size) { true }

private fun tryCreateNodeEcdh(curve: EcdhCurve): NodeEcdh? {
    if (!nodeCurveSupported[curve.ordinal]) return null
    return try {
        createECDH(curve.curveName)
    } catch (_: Throwable) {
        nodeCurveSupported[curve.ordinal] = false
        null
    }
}

private fun unpackRawSecret(secret: ByteArray): ByteArray {
    require(secret.size >= 4) { "Invalid secret key format" }
    val length = secret[3].toInt() and 0xFF
    require(secret.size - 4 == length) { "Length does not match" }
    return secret.copyOfRange(4, secret.size)
}

internal actual fun createEcdhProvider(curve: EcdhCurve): EcdhProvider {
    val ecdh = tryCreateNodeEcdh(curve) ?: return PureEcdhProvider(curve.toEllipticCurve())
    return try {
        ecdh.generateKeys()
        NodeEcdhProvider(curve, ecdh)
    } catch (_: Throwable) {
        nodeCurveSupported[curve.ordinal] = false
        PureEcdhProvider(curve.toEllipticCurve())
    }
}

internal actual fun createEcdhProvider(curve: EcdhCurve, secret: ByteArray): EcdhProvider {
    val rawSecret = unpackRawSecret(secret)
    val ecdh = tryCreateNodeEcdh(curve) ?: return PureEcdhProvider(curve.toEllipticCurve(), secret)
    return try {
        ecdh.setPrivateKey(rawSecret.asInt8Array())
        NodeEcdhProvider(curve, ecdh)
    } catch (_: Throwable) {
        PureEcdhProvider(curve.toEllipticCurve(), secret)
    }
}

private fun ByteArray.asInt8Array(): Int8Array = unsafeCast<Int8Array>()

private fun Uint8Array.toByteArray(): ByteArray =
    Int8Array(buffer, byteOffset, byteLength).unsafeCast<ByteArray>().copyOf()

/**
 * Node.js `node:crypto`-backed ECDH key exchange provider
 */
internal class NodeEcdhProvider internal constructor(
    private val curve: EcdhCurve,
    private val ecdh: NodeEcdh,
) : EcdhProvider {

    override fun keyExchange(ecPub: ByteArray, isHash: Boolean): ByteArray {
        val shared = ecdh.computeSecret(ecPub.asInt8Array()).toByteArray()
        return if (isHash) MD5.hash(shared.copyOfRange(0, curve.packSize)) else shared
    }

    override fun packPublic(compress: Boolean): ByteArray {
        val format = if (compress) "compressed" else "uncompressed"
        return ecdh.getPublicKey(null, format).toByteArray()
    }

    override fun packSecret(): ByteArray {
        val raw = ecdh.getPrivateKey().toByteArray()
        val firstNonZero = raw.indexOfFirst { it != 0.toByte() }
        val secretBytes = when {
            firstNonZero < 0 -> byteArrayOf(0)
            firstNonZero == 0 -> raw
            else -> raw.copyOfRange(firstNonZero, raw.size)
        }
        return ByteArray(secretBytes.size + 4).also { result ->
            result[3] = secretBytes.size.toByte()
            secretBytes.copyInto(result, 4)
        }
    }
}
