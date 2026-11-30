package org.ntqqrev.acidify.internal.crypto.ecdh

/**
 * Supported elliptic curves for ECDH key exchange
 */
internal enum class EcdhCurve(
    val curveName: String,
    val packSize: Int,
) {
    Secp192K1("secp192k1", 24),
    Prime256V1("prime256v1", 16),
}
