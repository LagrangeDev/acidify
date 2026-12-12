package org.ntqqrev.acidify.internal.crypto.ecdh

/**
 * ECDH (Elliptic Curve Diffie-Hellman) key exchange provider
 */
internal interface EcdhProvider {
    /**
     * Key exchange with another party's public key
     */
    fun keyExchange(ecPub: ByteArray, isHash: Boolean): ByteArray

    /**
     * Pack public key (compressed or uncompressed format)
     */
    fun packPublic(compress: Boolean): ByteArray

    /**
     * Pack secret key in the format: [4 bytes header] + secret bytes
     */
    fun packSecret(): ByteArray
}

internal expect fun createEcdhProvider(curve: EcdhCurve): EcdhProvider

internal expect fun createEcdhProvider(curve: EcdhCurve, secret: ByteArray): EcdhProvider
