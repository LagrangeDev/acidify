package org.ntqqrev.acidify.api

import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.service.system.FetchDbDecryptKey
import org.ntqqrev.acidify.internal.service.system.FetchDbEncryptKey
import org.ntqqrev.acidify.model.DbEncryptKey

/**
 * NTQQ local SQLCipher database key provisioning and recovery operations (`OidbSvcTrpcTcp.0xcde`).
 */
public class DatabaseApi internal constructor(
    private val client: AcidifyClient<*>,
) {
    /**
     * Requests a new SQLCipher database encryption key and its opaque server metadata (`ps_key`)
     * via `OidbSvcTrpcTcp.0xcde_1`.
     *
     * @param keyType Server key type identifier (NTQQ desktop defaults to `0`).
     */
    public suspend fun requestEncryptKey(keyType: Int = 0): DbEncryptKey =
        client.callService(FetchDbEncryptKey, keyType)

    /**
     * Recovers the plaintext SQLCipher database key for the given [meta] (`ps_key` from the
     * 1024-byte `QQ_NT DB` file header) via `OidbSvcTrpcTcp.0xcde_2`.
     */
    public suspend fun requestDecryptKey(meta: ByteArray): ByteArray {
        require(meta.isNotEmpty()) { "Database key metadata (ps_key) must not be empty" }
        return client.callService(FetchDbDecryptKey, meta)
    }
}
