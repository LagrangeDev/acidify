package org.ntqqrev.acidify.api

public data class QrCodeSession(
    public val url: String,
    public val png: ByteArray,
    public val qrSig: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is QrCodeSession) return false
        return url == other.url && png.contentEquals(other.png) && qrSig.contentEquals(other.qrSig)
    }

    override fun hashCode(): Int {
        var result = url.hashCode()
        result = 31 * result + png.contentHashCode()
        result = 31 * result + qrSig.contentHashCode()
        return result
    }
}
