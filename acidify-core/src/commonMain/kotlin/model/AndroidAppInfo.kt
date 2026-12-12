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

    public companion object {
        private val json = Json { ignoreUnknownKeys = true }

        public fun fromJson(raw: String): AndroidAppInfo = json.decodeFromString(raw)
    }
}
