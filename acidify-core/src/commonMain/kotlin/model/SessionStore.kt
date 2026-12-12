package org.ntqqrev.acidify.model

/**
 * Common session ticket and device identity contract across PC and Android protocols.
 */
public sealed interface SessionStore {
    public val uin: Long
    public val uid: String
    public val guid: ByteArray
    public val deviceName: String
    public val a2: ByteArray
    public val d2: ByteArray
    public val d2Key: ByteArray

    public fun clearCredentials()
    public fun toJson(): String
}
