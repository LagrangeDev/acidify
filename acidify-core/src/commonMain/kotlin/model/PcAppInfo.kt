package org.ntqqrev.acidify.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.ntqqrev.acidify.ProtocolKind

/**
 * PC NTQQ client fingerprint metadata (Windows / macOS / Linux).
 */
@Serializable
public data class PcAppInfo(
    public override val os: String,
    public val kernel: String,
    public override val vendorOs: String,
    public override val currentVersion: String,
    public val miscBitmap: Int,
    public override val ptVersion: String,
    public override val ssoVersion: Int,
    public override val packageName: String,
    public val wtLoginSdk: String,
    public override val appId: Int,
    public override val subAppId: Int,
    public override val appClientVersion: Int,
    public val mainSigMap: Int,
    public val subSigMap: Int,
    public val ntLoginType: Int,
) : AppInfo {
    override val protocolKind: ProtocolKind
        get() = ProtocolKind.PC

    override val qua: String
        get() {
            val platform = when (os.lowercase()) {
                "windows" -> "WIN"
                "mac", "macos" -> "MAC"
                "linux" -> "LNX"
                else -> os.uppercase()
            }
            return "V1_${platform}_NQ_${currentVersion.replace('-', '_')}_GW_B"
        }

    override fun toJson(): String = json.encodeToString(this)

    public companion object {
        private val json = Json { ignoreUnknownKeys = true }

        public fun fromJson(raw: String): PcAppInfo = json.decodeFromString(raw)
    }
}
