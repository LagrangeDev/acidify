package org.ntqqrev.acidify.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.Json
import kotlin.random.Random
import kotlin.time.Clock

/**
 * Serializable session tickets and stable device identity for a PC NTQQ account.
 */
@Serializable
public class PcSessionStore(
    public override var uin: Long = 0L,
    public override var uid: String = "",
    public override var a2: ByteArray = ByteArray(0),
    public override var d2: ByteArray = ByteArray(0),
    public override var d2Key: ByteArray = ByteArray(16),
    public var tgtgt: ByteArray = ByteArray(0),
    public var encryptedA1: ByteArray = ByteArray(0),
    public var noPicSig: ByteArray = ByteArray(0),
    public var qrSig: ByteArray = ByteArray(0),
    public override var guid: ByteArray = Random.nextBytes(16),
    public override var deviceName: String = "Acidify-${
        guid.take(3).joinToString("") { it.toUByte().toString(16).padStart(2, '0') }
    }",
    public var credentialsUpdatedAtEpochSeconds: Long? = null,
) : SessionStore {
    @Transient
    internal var keySig: ByteArray? = null

    @Transient
    internal var exchangeKey: ByteArray? = null

    @Transient
    internal var unusualCookies: String? = null

    override fun clearCredentials() {
        credentialsUpdatedAtEpochSeconds = null
        a2 = ByteArray(0)
        d2 = ByteArray(0)
        d2Key = ByteArray(16)
        tgtgt = ByteArray(0)
        encryptedA1 = ByteArray(0)
        noPicSig = ByteArray(0)
        qrSig = ByteArray(0)
        keySig = null
        exchangeKey = null
        unusualCookies = null
    }

    public fun refreshDeviceGuid() {
        guid = Random.nextBytes(16)
    }

    internal fun updateCredentials(a1: ByteArray, a2: ByteArray, d2: ByteArray, d2Key: ByteArray) {
        require(a1.isNotEmpty() && a2.isNotEmpty() && d2.isNotEmpty() && d2Key.size == 16) {
            "Incomplete login credentials"
        }
        encryptedA1 = a1
        this.a2 = a2
        this.d2 = d2
        this.d2Key = d2Key
        credentialsUpdatedAtEpochSeconds = Clock.System.now().epochSeconds
    }

    override fun toJson(): String = json.encodeToString(this)

    public companion object {
        private val json = Json { ignoreUnknownKeys = true }

        public fun empty(): PcSessionStore = PcSessionStore()

        public fun fromJson(raw: String): PcSessionStore = json.decodeFromString(raw)
    }
}
