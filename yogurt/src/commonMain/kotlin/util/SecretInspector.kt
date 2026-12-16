package org.ntqqrev.yogurt.util

import com.github.ajalt.mordant.rendering.TextColors
import com.github.ajalt.mordant.terminal.Terminal
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.ntqqrev.acidify.model.AndroidSessionStore
import org.ntqqrev.acidify.model.PcSessionStore
import org.ntqqrev.ktfs.withFs
import org.ntqqrev.yogurt.Paths
import org.ntqqrev.yogurt.config.YogurtConfig

object SecretInspector {
    const val ENV_REVEAL_SECRETS: String = "YOGURT_REVEAL_SECRETS"

    fun isRevealEnabled(config: YogurtConfig, forceReveal: Boolean = false): Boolean {
        if (forceReveal || config.debug.revealSecrets) return true
        val env = getEnvValue(ENV_REVEAL_SECRETS)?.trim()?.lowercase() ?: return false
        return env == "1" || env == "true" || env == "yes" || env == "on"
    }

    fun formatSecret(value: String, reveal: Boolean, isPassword: Boolean = false): String {
        if (value.isEmpty()) return TextColors.gray("<未配置/空>")
        if (reveal) {
            return TextColors.brightYellow("\"$value\"") + TextColors.gray(" (len=${value.length})")
        }
        if (isPassword || value.length <= 6) {
            return "已配置 (len=${value.length}, \"********\")"
        }
        val head = value.take(2)
        val tail = value.takeLast(2)
        return "已配置 (len=${value.length}, \"$head****$tail\")"
    }

    fun printSecretsSummary(t: Terminal, config: YogurtConfig, forceReveal: Boolean = false) {
        val reveal = isRevealEnabled(config, forceReveal)
        val p = config.protocol

        if (reveal) {
            t.println(TextColors.brightYellow("⚠ 已开启明文凭据显示（截图或分享日志前请注意打码）："))
        } else {
            t.println(
                TextColors.cyan(
                    "凭据自检摘要（脱敏模式；设置 debug.revealSecrets=true 或运行 --show-secrets 可查看明文）：",
                ),
            )
        }

        t.println("  - QQ 账号 (protocol.uin):       ${p.uin.takeIf { it != 0L } ?: "0 (扫码任意号)"}")
        if (p.isMobile || p.password.isNotEmpty()) {
            t.println("  - 登录密码 (protocol.password): ${formatSecret(p.password, reveal, isPassword = true)}")
        }
        t.println("  - 签名服务 (signApiUrl):        ${p.signApiUrl.ifBlank { "<未配置>" }}")
        t.println("  - Lagrange SignToken:           ${formatSecret(p.pcLagrangeSignToken, reveal)}")
        t.println("  - Milky HTTP AccessToken:       ${formatSecret(config.milky.http.accessToken, reveal)}")
        config.milky.webhook.endpoints.forEachIndexed { index, endpoint ->
            t.println(
                "  - Webhook[$index] (${endpoint.url.ifBlank { "<空URL>" }}) Token: " +
                    formatSecret(endpoint.accessToken, reveal),
            )
        }

        if (forceReveal) {
            printStoredSessionInspect(t)
        }
    }

    private fun printStoredSessionInspect(t: Terminal) = withFs {
        t.println(TextColors.cyan("本地会话文件状态检查："))
        if (Paths.pcSessionStore.exists) {
            runCatching {
                val pc = PcSessionStore.fromJson(Paths.pcSessionStore.readText())
                t.println(
                    "  - ${Paths.pcSessionStore}: uin=${pc.uin}, uid=${pc.uid.ifEmpty { "<空>" }}, " +
                        "device=${pc.deviceName}, guid=${pc.guid.toHexString()}, " +
                        "a2=${pc.a2.size}B, d2=${pc.d2.size}B, a1=${pc.encryptedA1.size}B",
                )
            }.onFailure {
                t.println(TextColors.red("  - ${Paths.pcSessionStore}: 解析失败 (${it.message})"))
            }
        } else {
            t.println(TextColors.gray("  - ${Paths.pcSessionStore}: 不存在"))
        }

        if (Paths.androidSessionStore.exists) {
            runCatching {
                val raw = Paths.androidSessionStore.readText()
                val hasPasswordKey = "password" in Json.parseToJsonElement(raw).jsonObject
                val android = AndroidSessionStore.fromJson(raw)
                t.println(
                    "  - ${Paths.androidSessionStore}: uin=${android.uin}, uid=${android.uid.ifEmpty { "<空>" }}, " +
                        "a2=${android.wloginSigs.a2.size}B, 落盘含password字段=$hasPasswordKey",
                )
            }.onFailure {
                t.println(TextColors.red("  - ${Paths.androidSessionStore}: 解析失败 (${it.message})"))
            }
        } else {
            t.println(TextColors.gray("  - ${Paths.androidSessionStore}: 不存在"))
        }
    }
}
