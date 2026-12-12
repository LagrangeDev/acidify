package org.ntqqrev.acidify.spi

/**
 * Extended signing contract required by Android / Harmony login flows (`energy` and `debugXwid`).
 */
public interface AndroidSignProvider : SignProvider {
    public suspend fun energy(data: String, salt: ByteArray): ByteArray
    public suspend fun debugXwid(uin: Long, data: String, guid: ByteArray): ByteArray
}
