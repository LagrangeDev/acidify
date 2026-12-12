package org.ntqqrev.yogurt

import org.ntqqrev.acidify.model.AndroidAppInfo
import org.ntqqrev.acidify.model.PcAppInfo
import org.ntqqrev.ktfs.withFs

object AppInfoRegistry {
    private val bundledPc: Map<String, PcAppInfo> = mapOf(
        "Linux/default" to PcAppInfo.Bundled.Linux,
        "Linux/39038" to PcAppInfo.Bundled.Linux_39038,
        "Linux/46494" to PcAppInfo.Bundled.Linux_46494,
        "Linux/54395" to PcAppInfo.Bundled.Linux_54395,
        "Mac/default" to PcAppInfo.Bundled.Mac,
        "Mac/52194" to PcAppInfo.Bundled.Mac_52194,
        "Mac/52892" to PcAppInfo.Bundled.Mac_52892,
        "Windows/default" to PcAppInfo.Bundled.Windows,
        "Windows/52230" to PcAppInfo.Bundled.Windows_52230,
    )

    private val bundledAndroid: Map<String, AndroidAppInfo> = mapOf(
        "AndroidPhone/default" to AndroidAppInfo.Bundled.AndroidPhone,
        "AndroidPhone/9.2.80" to AndroidAppInfo.Bundled.AndroidPhone_9_2_80,
        "AndroidPad/default" to AndroidAppInfo.Bundled.AndroidPad,
        "AndroidPad/9.2.80" to AndroidAppInfo.Bundled.AndroidPad_9_2_80,
        "Harmony/default" to AndroidAppInfo.Bundled.Harmony,
        "Harmony/9.2.71" to AndroidAppInfo.Bundled.Harmony_9_2_71,
    )

    fun resolvePc(os: String, version: String): PcAppInfo = withFs {
        if (version == "custom") {
            require(Paths.customAppInfo.exists) {
                "未找到自定义 AppInfo 文件: ${Paths.customAppInfo}"
            }
            PcAppInfo.fromJson(Paths.customAppInfo.readText())
        } else {
            bundledPc["$os/$version"]
                ?: bundledPc["$os/default"]
                ?: error("未找到匹配的 PC AppInfo: $os/$version")
        }
    }

    fun resolveAndroid(os: String, version: String): AndroidAppInfo = withFs {
        if (version == "custom") {
            require(Paths.customAppInfo.exists) {
                "未找到自定义 AppInfo 文件: ${Paths.customAppInfo}"
            }
            AndroidAppInfo.fromJson(Paths.customAppInfo.readText())
        } else {
            bundledAndroid["$os/$version"]
                ?: bundledAndroid["$os/default"]
                ?: error("未找到匹配的移动 AppInfo: $os/$version")
        }
    }
}
