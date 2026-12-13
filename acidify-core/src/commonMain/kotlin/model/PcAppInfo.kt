package org.ntqqrev.acidify.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.ntqqrev.acidify.ProtocolKind

/**
 * PC NTQQ client fingerprint metadata (Windows / macOS / Linux).
 */
@Serializable
public data class PcAppInfo(
    @SerialName("Os") public override val os: String,
    @SerialName("Kernel") public val kernel: String,
    @SerialName("VendorOs") public override val vendorOs: String,
    @SerialName("CurrentVersion") public override val currentVersion: String,
    @SerialName("MiscBitmap") public val miscBitmap: Int,
    @SerialName("PtVersion") public override val ptVersion: String,
    @SerialName("SsoVersion") public override val ssoVersion: Int,
    @SerialName("PackageName") public override val packageName: String,
    @SerialName("WtLoginSdk") public val wtLoginSdk: String,
    @SerialName("AppId") public override val appId: Int,
    @SerialName("SubAppId") public override val subAppId: Int,
    @SerialName("AppClientVersion") public override val appClientVersion: Int,
    @SerialName("MainSigMap") public val mainSigMap: Int,
    @SerialName("SubSigMap") public val subSigMap: Int,
    @SerialName("NTLoginType") public val ntLoginType: Int,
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

    public object Bundled {
        public val Linux_39038: PcAppInfo = PcAppInfo(
            os = "Linux",
            kernel = "Linux",
            vendorOs = "linux",
            currentVersion = "3.2.19-39038",
            miscBitmap = 32764,
            ptVersion = "2.0.0",
            ssoVersion = 19,
            packageName = "com.tencent.qq",
            wtLoginSdk = "nt.wtlogin.0.0.1",
            appId = 1600001615,
            subAppId = 537313942,
            appClientVersion = 39038,
            mainSigMap = 169742560,
            subSigMap = 0,
            ntLoginType = 1,
        )

        public val Linux_46494: PcAppInfo = PcAppInfo(
            os = "Linux",
            kernel = "Linux",
            vendorOs = "linux",
            currentVersion = "3.2.26-46494",
            miscBitmap = 32764,
            ptVersion = "2.0.0",
            ssoVersion = 19,
            packageName = "com.tencent.qq",
            wtLoginSdk = "nt.wtlogin.0.0.1",
            appId = 1600001615,
            subAppId = 537345891,
            appClientVersion = 46494,
            mainSigMap = 169742560,
            subSigMap = 0,
            ntLoginType = 1,
        )

        public val Linux_54395: PcAppInfo = PcAppInfo(
            os = "Linux",
            kernel = "Linux",
            vendorOs = "linux",
            currentVersion = "3.2.35-54395",
            miscBitmap = 32764,
            ptVersion = "2.0.0",
            ssoVersion = 19,
            packageName = "com.tencent.qq",
            wtLoginSdk = "nt.wtlogin.0.0.1",
            appId = 1600001615,
            subAppId = 537403759,
            appClientVersion = 54395,
            mainSigMap = 169742560,
            subSigMap = 0,
            ntLoginType = 1,
        )

        public val Mac_52194: PcAppInfo = PcAppInfo(
            os = "Mac",
            kernel = "Darwin",
            vendorOs = "macos",
            currentVersion = "7.0.0-52194",
            miscBitmap = 32764,
            ptVersion = "2.0.0",
            ssoVersion = 23,
            packageName = "com.tencent.qq",
            wtLoginSdk = "nt.wtlogin.0.0.1",
            appId = 1600001602,
            subAppId = 537379435,
            appClientVersion = 52194,
            mainSigMap = 169742560,
            subSigMap = 0,
            ntLoginType = 5,
        )

        public val Mac_52892: PcAppInfo = PcAppInfo(
            os = "Mac",
            kernel = "Darwin",
            vendorOs = "macos",
            currentVersion = "7.0.1-52892",
            miscBitmap = 32764,
            ptVersion = "2.0.0",
            ssoVersion = 23,
            packageName = "com.tencent.qq",
            wtLoginSdk = "nt.wtlogin.0.0.1",
            appId = 1600001602,
            subAppId = 537382843,
            appClientVersion = 52892,
            mainSigMap = 169742560,
            subSigMap = 0,
            ntLoginType = 5,
        )

        public val Windows_52230: PcAppInfo = PcAppInfo(
            os = "Windows",
            kernel = "Windows_NT",
            vendorOs = "win32",
            currentVersion = "9.9.33-52230",
            miscBitmap = 32764,
            ptVersion = "2.0.0",
            ssoVersion = 23,
            packageName = "com.tencent.qq",
            wtLoginSdk = "nt.wtlogin.0.0.1",
            appId = 1600001604,
            subAppId = 537379411,
            appClientVersion = 52230,
            mainSigMap = 169742560,
            subSigMap = 0,
            ntLoginType = 5,
        )

        public val Linux: PcAppInfo = Linux_54395
        public val Mac: PcAppInfo = Mac_52892
        public val Windows: PcAppInfo = Windows_52230

        public val all: Map<String, PcAppInfo> = linkedMapOf(
            "Linux_54395" to Linux_54395,
            "Linux_46494" to Linux_46494,
            "Linux_39038" to Linux_39038,
            "Mac_52892" to Mac_52892,
            "Mac_52194" to Mac_52194,
            "Windows_52230" to Windows_52230,
        )
    }

    public companion object {
        private val json = Json { ignoreUnknownKeys = true }

        public fun fromJson(raw: String): PcAppInfo = json.decodeFromString(raw)
    }
}
