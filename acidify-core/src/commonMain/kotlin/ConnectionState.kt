package org.ntqqrev.acidify

/**
 * Explicit lifecycle state of an [AcidifyClient] connection.
 */
public sealed interface ConnectionState {
    public data object Disconnected : ConnectionState
    public data object Connecting : ConnectionState
    public data object Connected : ConnectionState
    public data class Online(public val uin: Long, public val uid: String) : ConnectionState
    public data object Closing : ConnectionState
}
