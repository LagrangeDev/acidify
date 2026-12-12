package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.model.SessionStore

public sealed interface TicketRenewalResult {
    public data class Success(public val session: SessionStore) : TicketRenewalResult

    public data class UnusualDevice(public val unusualSig: ByteArray) : TicketRenewalResult {
        override fun equals(other: Any?): Boolean =
            this === other || (other is UnusualDevice && unusualSig.contentEquals(other.unusualSig))

        override fun hashCode(): Int = unusualSig.contentHashCode()
    }

    public data class Rejected(
        public val code: Int,
        public val title: String,
        public val message: String,
    ) : TicketRenewalResult
}
