package org.ntqqrev.acidify.model

/**
 * SSO body encryption mode used when sending a packet.
 */
public enum class SsoEncryptType(internal val underlying: Byte) {
    /** Unencrypted payload. */
    None(0),

    /** TEA-encrypted with the active session `d2Key`. */
    WithD2Key(1),

    /** TEA-encrypted with an all-zero 16-byte key (typically used before login). */
    WithEmptyKey(2),
}
