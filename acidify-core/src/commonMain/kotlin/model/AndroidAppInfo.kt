package org.ntqqrev.acidify.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.ntqqrev.acidify.ProtocolKind

/**
 * Mobile NTQQ client fingerprint metadata (Android Phone / Android Pad / Harmony).
 */
@Serializable
public data class AndroidAppInfo(
    @SerialName("Os") public override val os: String,
    @SerialName("Kernel") public val kernel: String = "",
    @SerialName("VendorOs") public override val vendorOs: String,
    @SerialName("Qua") public override val qua: String,
    @SerialName("CurrentVersion") public override val currentVersion: String,
    @SerialName("PtVersion") public override val ptVersion: String,
    @SerialName("SsoVersion") public override val ssoVersion: Int,
    @SerialName("PackageName") public override val packageName: String,
    @SerialName("ApkSignatureMd5") public val apkSignatureMd5: ByteArray = ByteArray(0),
    @SerialName("SdkInfo") public val sdkInfo: WtLoginSdkInfo,
    @SerialName("AppId") public override val appId: Int,
    @SerialName("SubAppId") public override val subAppId: Int,
    @SerialName("AppClientVersion") public override val appClientVersion: Int,
) : AppInfo {
    @Serializable
    public data class WtLoginSdkInfo(
        @SerialName("SdkBuildTime") public val sdkBuildTime: Long,
        @SerialName("SdkVersion") public val sdkVersion: String,
        @SerialName("MiscBitMap") public val miscBitMap: Long,
        @SerialName("SubSigMap") public val subSigMap: Long,
        @SerialName("MainSigMap") public val mainSigMap: Long,
    )

    override val protocolKind: ProtocolKind
        get() = if (os.equals("Harmony", ignoreCase = true)) ProtocolKind.HARMONY else ProtocolKind.ANDROID

    override fun toJson(): String = json.encodeToString(this)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AndroidAppInfo) return false
        return os == other.os &&
                kernel == other.kernel &&
                vendorOs == other.vendorOs &&
                qua == other.qua &&
                currentVersion == other.currentVersion &&
                ptVersion == other.ptVersion &&
                ssoVersion == other.ssoVersion &&
                packageName == other.packageName &&
                apkSignatureMd5.contentEquals(other.apkSignatureMd5) &&
                sdkInfo == other.sdkInfo &&
                appId == other.appId &&
                subAppId == other.subAppId &&
                appClientVersion == other.appClientVersion
    }

    override fun hashCode(): Int {
        var result = os.hashCode()
        result = 31 * result + kernel.hashCode()
        result = 31 * result + vendorOs.hashCode()
        result = 31 * result + qua.hashCode()
        result = 31 * result + currentVersion.hashCode()
        result = 31 * result + ptVersion.hashCode()
        result = 31 * result + ssoVersion
        result = 31 * result + packageName.hashCode()
        result = 31 * result + apkSignatureMd5.contentHashCode()
        result = 31 * result + sdkInfo.hashCode()
        result = 31 * result + appId
        result = 31 * result + subAppId
        result = 31 * result + appClientVersion
        return result
    }

    public object Sig {
        public const val WLOGIN_A5: Long = 1 shl 1
        public const val WLOGIN_RESERVED: Long = 1 shl 4
        public const val WLOGIN_STWEB: Long = 1 shl 5
        public const val WLOGIN_A2: Long = 1 shl 6
        public const val WLOGIN_ST: Long = 1 shl 7
        public const val WLOGIN_LSKEY: Long = 1 shl 9
        public const val WLOGIN_SKEY: Long = 1 shl 12
        public const val WLOGIN_SIG64: Long = 1 shl 13
        public const val WLOGIN_OPENKEY: Long = 1 shl 14
        public const val WLOGIN_TOKEN: Long = 1 shl 15
        public const val WLOGIN_VKEY: Long = 1 shl 17
        public const val WLOGIN_D2: Long = 1 shl 18
        public const val WLOGIN_SID: Long = 1 shl 19
        public const val WLOGIN_PSKEY: Long = 1 shl 20
        public const val WLOGIN_AQSIG: Long = 1 shl 21
        public const val WLOGIN_LHSIG: Long = 1 shl 22
        public const val WLOGIN_PAYTOKEN: Long = 1 shl 23
        public const val WLOGIN_PF: Long = 1 shl 24
        public const val WLOGIN_DA2: Long = 1 shl 25
        public const val WLOGIN_QRPUSH: Long = 1 shl 26
        public const val WLOGIN_PT4TOKEN: Long = 1 shl 27
    }

    public object Bundled {
        private val defaultMainSigMap: Long =
            Sig.WLOGIN_A5 or Sig.WLOGIN_RESERVED or Sig.WLOGIN_STWEB or Sig.WLOGIN_A2 or Sig.WLOGIN_ST or
                    Sig.WLOGIN_LSKEY or Sig.WLOGIN_SKEY or Sig.WLOGIN_SIG64 or Sig.WLOGIN_VKEY or Sig.WLOGIN_D2 or
                    Sig.WLOGIN_SID or Sig.WLOGIN_PSKEY or Sig.WLOGIN_AQSIG or Sig.WLOGIN_LHSIG or Sig.WLOGIN_PAYTOKEN or
                    65536L

        private val defaultApkSigMd5: ByteArray = "a6b745bf24a2c277527716f6f36eb68d".hexToByteArray()

        public val AndroidPhone_9_2_80: AndroidAppInfo = AndroidAppInfo(
            os = "Android",
            vendorOs = "android",
            qua = "V1_AND_SQ_9.2.80_13690_YYB_D",
            currentVersion = "9.2.80.90316290",
            ptVersion = "9.2.80",
            ssoVersion = 22,
            packageName = "com.tencent.mobileqq",
            apkSignatureMd5 = defaultApkSigMd5,
            sdkInfo = WtLoginSdkInfo(
                sdkBuildTime = 1757058014,
                sdkVersion = "6.0.0.2589",
                miscBitMap = 150470524,
                subSigMap = 66560,
                mainSigMap = defaultMainSigMap,
            ),
            appId = 16,
            subAppId = 537348293,
            appClientVersion = 0,
        )

        public val AndroidPad_9_2_80: AndroidAppInfo = AndroidAppInfo(
            os = "ANDROID",
            vendorOs = "android",
            qua = "V1_AND_SQ_9.2.80_13690_YYB_D",
            currentVersion = "9.2.80.90316290",
            ptVersion = "9.2.80",
            ssoVersion = 22,
            packageName = "com.tencent.mobileqq",
            apkSignatureMd5 = defaultApkSigMd5,
            sdkInfo = WtLoginSdkInfo(
                sdkBuildTime = 1757058014,
                sdkVersion = "6.0.0.2589",
                miscBitMap = 150470524,
                subSigMap = 66560,
                mainSigMap = defaultMainSigMap,
            ),
            appId = 16,
            subAppId = 537348332,
            appClientVersion = 0,
        )

        public val Harmony_9_2_71: AndroidAppInfo = AndroidAppInfo(
            os = "Harmony",
            vendorOs = "HarmonyOS",
            qua = "",
            currentVersion = "9.2.71",
            ptVersion = "9.2.71",
            ssoVersion = 22,
            packageName = "com.tencent.mqq",
            apkSignatureMd5 = ByteArray(0),
            sdkInfo = WtLoginSdkInfo(
                sdkBuildTime = 1757058014,
                sdkVersion = "6.0.0.2589",
                miscBitMap = 150470524,
                subSigMap = 66560,
                mainSigMap = defaultMainSigMap,
            ),
            appId = 16,
            subAppId = 537390531,
            appClientVersion = 0,
        )

        public val AndroidPhone: AndroidAppInfo = AndroidPhone_9_2_80
        public val AndroidPad: AndroidAppInfo = AndroidPad_9_2_80
        public val Harmony: AndroidAppInfo = Harmony_9_2_71

        public val all: Map<String, AndroidAppInfo> = linkedMapOf(
            "AndroidPhone_9_2_80" to AndroidPhone_9_2_80,
            "AndroidPad_9_2_80" to AndroidPad_9_2_80,
            "Harmony_9_2_71" to Harmony_9_2_71,
        )
    }

    public companion object {
        private val json = Json { ignoreUnknownKeys = true }

        public fun fromJson(raw: String): AndroidAppInfo = json.decodeFromString(raw)
    }
}
