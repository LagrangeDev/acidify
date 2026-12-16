package org.ntqqrev.acidify.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.random.Random

@Serializable
public class AndroidSessionStore(
    public override var uin: Long,
    public var password: String = "",
    public override var uid: String = "",
    public var state: State = State(),
    public var wloginSigs: WLoginSigs = WLoginSigs(),
    public override var guid: ByteArray = Random.nextBytes(16),
    public var androidId: String = Random.nextBytes(8).toHexString(),
    public var qimei: String = Random.nextBytes(18).toHexString(),
    public override var deviceName: String = "Acidify-${Random.nextBytes(3).toHexString()}",
) : SessionStore {
    @Serializable
    public class WLoginSigs(
        public var a2: ByteArray = ByteArray(0),
        public var a2Key: ByteArray = ByteArray(16),
        public var d2: ByteArray = ByteArray(0),
        public var d2Key: ByteArray = ByteArray(16),
        public var a1: ByteArray = ByteArray(0),
        public var a1Key: ByteArray = ByteArray(16),
        public var noPicSig: ByteArray = ByteArray(0),
        public var tgtgtKey: ByteArray = Random.nextBytes(16),
        public var ksid: ByteArray = ByteArray(0),
        public var superKey: ByteArray = ByteArray(0),
        public var stKey: ByteArray = ByteArray(0),
        public var stWeb: ByteArray = ByteArray(0),
        public var st: ByteArray = ByteArray(0),
        public var wtSessionTicket: ByteArray = ByteArray(0),
        public var wtSessionTicketKey: ByteArray = ByteArray(0),
        public var randomKey: ByteArray = ByteArray(16),
        public var sKey: ByteArray = ByteArray(0),
        public var psKey: Map<String, String> = emptyMap(),
    ) {
        public fun clear() {
            a2 = ByteArray(0)
            d2 = ByteArray(0)
            d2Key = ByteArray(16)
            a1 = ByteArray(0)
            tgtgtKey = Random.nextBytes(16)
            randomKey = ByteArray(16)
        }
    }

    @Serializable
    public class State(
        public var tlv104: ByteArray? = null,
        public var tlv547: ByteArray? = null,
        public var tlv174: ByteArray? = null,
        public var keyExchangeSession: KeyExchangeSession? = null,
        public var cookie: String? = null,
        public var qrSig: ByteArray? = null,
    ) {
        @Serializable
        public class KeyExchangeSession(
            public var sessionTicket: ByteArray,
            public var sessionKey: ByteArray,
        )
    }

    override val a2: ByteArray get() = wloginSigs.a2
    override val d2: ByteArray get() = wloginSigs.d2
    override val d2Key: ByteArray get() = wloginSigs.d2Key

    override fun clearCredentials() {
        wloginSigs.clear()
        state = State()
    }

    /** 默认导出时自动剔除明文 password；如需包含明文密码可调用 `toJson(includePassword = true)`。 */
    override fun toJson(): String = toJson(includePassword = false)

    public fun toJson(includePassword: Boolean): String {
        if (includePassword) {
            return json.encodeToString(this)
        }
        val obj = json.encodeToJsonElement(serializer(), this).jsonObject
        return json.encodeToString(JsonObject.serializer(), JsonObject(obj - "password"))
    }

    public companion object {
        private val json = Json { ignoreUnknownKeys = true }

        public fun empty(uin: Long, password: String): AndroidSessionStore =
            AndroidSessionStore(uin = uin, password = password)

        public fun fromJson(raw: String): AndroidSessionStore = json.decodeFromString(raw)
    }
}
