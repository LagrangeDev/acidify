package org.ntqqrev.yogurt.config

import kotlinx.serialization.Serializable

@Serializable
data class ProtocolConfig(
    val uin: Long = 0L,
    val password: String = "",
    val os: String = "Linux",
    val version: String = "default",
    val signApiUrl: String = "",
    val signApiHttpProxy: String = "",
    val pcLagrangeSignToken: String = "",
    val androidUseLegacySign: Boolean = false,
    val autoRenewSession: Boolean = true,
) {
    val isPc: Boolean
        get() = os == "Linux" || os == "Mac" || os == "Windows"

    val isMobile: Boolean
        get() = os == "AndroidPhone" || os == "AndroidPad" || os == "Harmony"
}
