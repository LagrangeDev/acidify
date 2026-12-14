package org.ntqqrev.acidify.model

import kotlinx.serialization.Serializable

/**
 * Temporary web SSO client key metadata returned by `OidbSvcTrpcTcp.0x102a_1`.
 *
 * @property clientKey Temporary hex ASCII client key string.
 * @property keyIndex Client key version index (typically `19` for desktop QQ NT).
 * @property expireTime Lifetime of the client key in seconds.
 */
@Serializable
public data class ClientKeyInfo(
    public val clientKey: String,
    public val keyIndex: Int,
    public val expireTime: Long,
)
