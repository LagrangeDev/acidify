package org.ntqqrev.acidify.api

/**
 * Common session activation contract shared by [PcAuthApi] and [AndroidAuthApi].
 */
public sealed interface AuthApi {
    public suspend fun online()
    public suspend fun offline()
}
