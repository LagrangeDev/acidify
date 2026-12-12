package org.ntqqrev.acidify.spi

/**
 * Extended signing contract required by Android / Harmony login flows (`energy` and `debugXwid`).
 */
public interface AndroidSignProvider : SignProvider {
    public suspend fun energy(
        uin: Long,
        data: String,
        guid: String,
        ver: String,
        version: String,
        qua: String,
    ): ByteArray

    public suspend fun debugXwid(
        uin: Long,
        data: String,
        guid: String,
        version: String,
        qua: String,
    ): ByteArray
}
