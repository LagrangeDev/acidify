package org.ntqqrev.acidify.spi

/**
 * Signature payload returned by an external NTQQ signing service.
 */
public data class SignResult(
    public val sign: ByteArray,
    public val token: ByteArray,
    public val extra: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SignResult) return false
        return sign.contentEquals(other.sign) &&
                token.contentEquals(other.token) &&
                extra.contentEquals(other.extra)
    }

    override fun hashCode(): Int {
        var result = sign.contentHashCode()
        result = 31 * result + token.contentHashCode()
        result = 31 * result + extra.contentHashCode()
        return result
    }
}
