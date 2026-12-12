package org.ntqqrev.acidify.api

public sealed interface QrCodePollResult {
    public data class Pending(
        public val status: QrCodeStatus,
        public val scannedUin: Long? = null,
    ) : QrCodePollResult

    public data class Confirmed(
        public val uin: Long,
        public val tgtgt: ByteArray,
        public val encryptedA1: ByteArray,
        public val noPicSig: ByteArray,
    ) : QrCodePollResult {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Confirmed) return false
            return uin == other.uin &&
                    tgtgt.contentEquals(other.tgtgt) &&
                    encryptedA1.contentEquals(other.encryptedA1) &&
                    noPicSig.contentEquals(other.noPicSig)
        }

        override fun hashCode(): Int {
            var result = uin.hashCode()
            result = 31 * result + tgtgt.contentHashCode()
            result = 31 * result + encryptedA1.contentHashCode()
            result = 31 * result + noPicSig.contentHashCode()
            return result
        }
    }
}
