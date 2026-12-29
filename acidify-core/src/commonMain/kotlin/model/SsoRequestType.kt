package org.ntqqrev.acidify.model

/**
 * Outer SSO frame protocol type used when sending a packet.
 */
public enum class SsoRequestType {
    /** Protocol 12 (`D2Auth`). */
    D2Auth,

    /** Protocol 13 (`Simple`). */
    Simple,
}
