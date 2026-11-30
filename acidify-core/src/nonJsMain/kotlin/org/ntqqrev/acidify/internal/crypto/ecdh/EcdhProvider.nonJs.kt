package org.ntqqrev.acidify.internal.crypto.ecdh

import org.ntqqrev.acidify.internal.crypto.hash.MD5
import kotlin.random.Random

private fun EcdhCurve.toEllipticCurve(): EllipticCurve = when (this) {
    EcdhCurve.Secp192K1 -> EllipticCurve.secp192k1
    EcdhCurve.Prime256V1 -> EllipticCurve.prime256v1
}

internal actual fun createEcdhProvider(curve: EcdhCurve): EcdhProvider =
    PureEcdhProvider(curve.toEllipticCurve())

internal actual fun createEcdhProvider(curve: EcdhCurve, secret: ByteArray): EcdhProvider =
    PureEcdhProvider(curve.toEllipticCurve(), secret)

/**
 * Pure-Kotlin ECDH (Elliptic Curve Diffie-Hellman) key exchange provider
 * using fixed-limb prime field arithmetic and Jacobian coordinates.
 */
internal class PureEcdhProvider : EcdhProvider {
    private val curve: EllipticCurve
    private val secret: IntArray
    private val publicPoint: AffinePoint

    constructor(curve: EllipticCurve) {
        this.curve = curve
        this.secret = generateSecret(curve)
        this.publicPoint = createPublic()
    }

    constructor(curve: EllipticCurve, secret: ByteArray) {
        this.curve = curve
        this.secret = unpackSecret(curve, secret)
        this.publicPoint = createPublic()
    }

    private fun createPublic(): AffinePoint {
        val result = curve.scalarMul(secret, curve.generator)
        if (result.isInfinity || !curve.isOnCurve(result)) {
            throw RuntimeException("Generated public key is not on the curve")
        }
        return result
    }

    override fun keyExchange(ecPub: ByteArray, isHash: Boolean): ByteArray {
        val bobPublic = unpackPublic(ecPub)
        val shared = curve.scalarMul(secret, bobPublic)
        if (shared.isInfinity) {
            throw IllegalArgumentException("Shared secret resulted in point at infinity")
        }
        val xBytes = ByteArray(curve.byteSize)
        curve.field.toBigEndianBytes(shared.x, xBytes, 0)
        return if (isHash) MD5.hash(xBytes.copyOfRange(0, curve.packSize)) else xBytes
    }

    override fun packPublic(compress: Boolean): ByteArray {
        val size = curve.byteSize
        return if (compress) {
            ByteArray(size + 1).also { result ->
                result[0] = if (curve.field.isEven(publicPoint.y)) 0x02 else 0x03
                curve.field.toBigEndianBytes(publicPoint.x, result, 1)
            }
        } else {
            ByteArray(size * 2 + 1).also { result ->
                result[0] = 0x04
                curve.field.toBigEndianBytes(publicPoint.x, result, 1)
                curve.field.toBigEndianBytes(publicPoint.y, result, 1 + size)
            }
        }
    }

    override fun packSecret(): ByteArray {
        val full = ByteArray(curve.byteSize)
        curve.field.toBigEndianBytes(secret, full, 0)
        val firstNonZero = full.indexOfFirst { it != 0.toByte() }
        val start = if (firstNonZero < 0) full.size - 1 else firstNonZero
        val rawLength = full.size - start
        return ByteArray(rawLength + 4).also { result ->
            result[3] = rawLength.toByte()
            full.copyInto(result, 4, start, full.size)
        }
    }

    private fun unpackPublic(publicKey: ByteArray): AffinePoint {
        val size = curve.byteSize
        val length = publicKey.size
        if (length != size * 2 + 1 && length != size + 1) {
            throw IllegalArgumentException("Length does not match")
        }

        val field = curve.field
        return when (publicKey[0]) {
            0x04.toByte() -> {
                if (length != size * 2 + 1) {
                    throw IllegalArgumentException("Invalid uncompressed public key length")
                }
                val px = field.alloc()
                val py = field.alloc()
                field.fromBigEndianBytes(publicKey, 1, size, px)
                field.fromBigEndianBytes(publicKey, 1 + size, size, py)
                val point = AffinePoint(px, py)
                if (!curve.isOnCurve(point)) {
                    throw IllegalArgumentException("Input point is not on the curve")
                }
                point
            }

            0x02.toByte(), 0x03.toByte() -> {
                if (length != size + 1) {
                    throw IllegalArgumentException("Invalid compressed public key length")
                }
                val px = field.alloc()
                field.fromBigEndianBytes(publicKey, 1, size, px)
                if (field.compare(px, field.p) >= 0) {
                    throw IllegalArgumentException("Invalid compressed public key: x >= p")
                }
                val py = curve.decompressY(px, oddY = publicKey[0] == 0x03.toByte())
                AffinePoint(px, py)
            }

            else -> throw IllegalArgumentException("Invalid public key format")
        }
    }

    companion object {
        private val random = Random.Default

        private fun generateSecret(curve: EllipticCurve): IntArray {
            val bytes = ByteArray(curve.byteSize)
            val candidate = curve.field.alloc()
            do {
                random.nextBytes(bytes)
                curve.field.fromBigEndianBytes(bytes, 0, bytes.size, candidate)
            } while (curve.field.isZero(candidate) || curve.field.compare(candidate, curve.n) >= 0)
            return candidate
        }

        private fun unpackSecret(curve: EllipticCurve, ecSec: ByteArray): IntArray {
            if (ecSec.size < 4) {
                throw IllegalArgumentException("Invalid secret key format")
            }
            val length = ecSec[3].toInt() and 0xFF
            if (ecSec.size - 4 != length) {
                throw IllegalArgumentException("Length does not match")
            }
            return reduceBigEndianModN(curve, ecSec, 4, length)
        }

        private fun reduceBigEndianModN(
            curve: EllipticCurve,
            bytes: ByteArray,
            offset: Int,
            length: Int,
        ): IntArray {
            val field = curve.field
            val result = field.alloc()
            // Fast path when length fits directly in curve byteSize
            if (length <= curve.byteSize) {
                field.fromBigEndianBytes(bytes, offset, length, result)
                while (field.compare(result, curve.n) >= 0) {
                    field.subRaw(result, curve.n, result)
                }
                return result
            }
            // General bit-by-bit shift-and-subtract for arbitrary-length big-endian secrets
            for (i in 0 until length) {
                val b = bytes[offset + i].toInt() and 0xFF
                for (bit in 7 downTo 0) {
                    var carry = (b ushr bit) and 1
                    for (j in 0 until curve.limbs) {
                        val v = result[j]
                        result[j] = (v shl 1) or carry
                        carry = v ushr 31
                    }
                    if (carry != 0 || field.compare(result, curve.n) >= 0) {
                        field.subRaw(result, curve.n, result)
                    }
                }
            }
            return result
        }
    }
}
