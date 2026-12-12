package org.ntqqrev.acidify.api

public enum class QrCodeStatus {
    WAITING_FOR_SCAN,
    WAITING_FOR_CONFIRMATION,
    CONFIRMED,
    EXPIRED,
    CANCELLED,
    UNKNOWN,
}
