package org.ntqqrev.acidify.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.random.Random

/**
 * Serializable session tickets and stable device identity for a PC NTQQ account.
 */
@Serializable
public class PcSessionStore(
    public override var uin: Long = 0L,
    public override var uid: String = "",
    public override var a2: ByteArray = ByteArray(0),
    public override var d2: ByteArray = ByteArray(0),
    public override var d2Key: ByteArray = ByteArray(0),
    public var encryptedA1: ByteArray = ByteArray(0),
    public var noPicSig: ByteArray = ByteArray(0),
    public var tgtgt: ByteArray = ByteArray(0),
    public override var guid: ByteArray = Random.nextBytes(16),
    public override var deviceName: String = "Acidify-${guid.take(3).joinToString("") { it.toUByte().toString(16).padStart(2, '0') }}",
) : SessionStore {
    override fun clearCredentials() {
        a2 = ByteArray(0)
        d2 = ByteArray(0)
        d2Key = ByteArray(0)
        encryptedA1 = ByteArray(0)
        noPicSig = ByteArray(0)
        tgtgt = ByteArray(0)
    }

    override fun toJson(): String = json.encodeToString(this)

    public companion object {
        private val json = Json { ignoreUnknownKeys = true }

        public fun empty(): PcSessionStore = PcSessionStore()

        public fun fromJson(raw: String): PcSessionStore = json.decodeFromString(raw)
    }
}
