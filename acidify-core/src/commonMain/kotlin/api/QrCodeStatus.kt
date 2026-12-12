package org.ntqqrev.acidify.api

public enum class QrCodeStatus(public val value: Byte) {
    UNKNOWN(-1),
    CONFIRMED(0),
    EXPIRED(17),
    WAITING_FOR_SCAN(48),
    WAITING_FOR_CONFIRMATION(53),
    CANCELLED(54),
    ;

    public companion object {
        internal fun fromByte(value: Byte): QrCodeStatus =
            entries.find { it.value == value } ?: UNKNOWN
    }
}
