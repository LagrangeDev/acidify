package org.ntqqrev.acidify.internal.crypto.ecdh

internal actual fun createEcdhProvider(curve: EcdhCurve): EcdhProvider =
    PureEcdhProvider(curve.toEllipticCurve())

internal actual fun createEcdhProvider(curve: EcdhCurve, secret: ByteArray): EcdhProvider =
    PureEcdhProvider(curve.toEllipticCurve(), secret)
