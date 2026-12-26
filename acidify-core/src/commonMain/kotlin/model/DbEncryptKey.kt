package org.ntqqrev.acidify.model

/**
 * SQLCipher encryption key and server-issued key metadata returned by `OidbSvcTrpcTcp.0xcde_1`
 * for NTQQ local databases (`nt_msg.db`, `profile_info.db`, `group_info.db`, etc.).
 *
 * @property key Plaintext SQLCipher database key.
 * @property meta Opaque server key metadata (`ps_key`) stored in the 1024-byte `QQ_NT DB` file header
 *   and later passed back to `OidbSvcTrpcTcp.0xcde_2` to recover [key].
 */
public class DbEncryptKey(
    public val key: ByteArray,
    public val meta: ByteArray,
)
