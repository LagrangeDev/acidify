package org.ntqqrev.yogurt

import com.github.ajalt.mordant.rendering.TextColors
import io.ktor.server.application.*
import io.ktor.server.plugins.di.*
import kotlinx.coroutines.runBlocking
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.ClientConfig
import org.ntqqrev.acidify.api.AndroidAuthApi
import org.ntqqrev.acidify.api.PcAuthApi
import org.ntqqrev.acidify.bot.AndroidBot
import org.ntqqrev.acidify.bot.AutoFetchIdentityResolver
import org.ntqqrev.acidify.bot.Bot
import org.ntqqrev.acidify.bot.BotConfig
import org.ntqqrev.acidify.bot.FaceCatalogCache
import org.ntqqrev.acidify.bot.PcBot
import org.ntqqrev.acidify.bot.ReconnectPolicy
import org.ntqqrev.acidify.bot.login
import org.ntqqrev.acidify.exception.UnexpectedUinException
import org.ntqqrev.acidify.exception.UnstableNetworkException
import org.ntqqrev.acidify.exception.WtLoginException
import org.ntqqrev.acidify.spi.AndroidUrlSignProvider
import org.ntqqrev.acidify.spi.LagrangeUrlSignProvider
import org.ntqqrev.yogurt.YogurtApp.config
import org.ntqqrev.yogurt.YogurtApp.t
import org.ntqqrev.yogurt.util.displayQrCode
import org.ntqqrev.yogurt.util.loadAndroidSession
import org.ntqqrev.yogurt.util.loadPcSession
import org.ntqqrev.yogurt.util.logHandler

fun Application.initializeBot(): Bot<*> {
    val protocol = config.protocol
    val identityResolver = AutoFetchIdentityResolver()
    val faceCatalog = FaceCatalogCache()
    val clientConfig = ClientConfig(
        identityResolver = identityResolver,
        faceDetailProvider = faceCatalog,
        minLogLevel = config.logging.coreLogLevel,
        logHandler = YogurtApp.logHandler,
    )
    val botConfig = BotConfig(
        reconnect = ReconnectPolicy(enabled = true),
        preloadContactsOnOnline = config.milky.preloadContacts,
    )

    val bot: Bot<*> = when {
        protocol.isPc -> {
            val appInfo = AppInfoRegistry.resolvePc(protocol.os, protocol.version)
            val session = loadPcSession(protocol.uin)
            val signProvider = LagrangeUrlSignProvider(
                url = protocol.signApiUrl,
                token = protocol.pcLagrangeSignToken,
                fallbackUin = protocol.uin,
                httpProxy = protocol.signApiHttpProxy.ifBlank { null },
            )
            t.println("使用协议 ${appInfo.os} ${appInfo.currentVersion} (subAppId=${appInfo.subAppId})")
            Bot(AcidifyClient.pc(appInfo, session, signProvider, this, clientConfig), botConfig)
        }

        protocol.isMobile -> {
            require(protocol.uin != 0L && protocol.password.isNotEmpty()) {
                "使用 Android/Harmony 协议登录时，请在 ${Paths.config} 中填写 protocol.uin 和 protocol.password"
            }
            val appInfo = AppInfoRegistry.resolveAndroid(protocol.os, protocol.version)
            val session = loadAndroidSession(protocol.uin, protocol.password)
            val signProvider = AndroidUrlSignProvider(
                url = protocol.signApiUrl,
                httpProxy = protocol.signApiHttpProxy.ifBlank { null },
            )
            t.println("使用协议 ${appInfo.os} ${appInfo.ptVersion} (subAppId=${appInfo.subAppId})")
            Bot(AcidifyClient.android(appInfo, session, signProvider, this, clientConfig), botConfig)
        }

        else -> error("不支持的协议 ${protocol.os}，当前支持 Linux、Mac、Windows、AndroidPhone、AndroidPad、Harmony")
    }

    dependencies {
        provide<Bot<*>> { bot } cleanup { runBlocking { it.shutdown() } }
    }
    return bot
}

private fun readInteractiveLineOrThrow(promptName: String): String =
    readlnOrNull()?.trim()
        ?: error("标准输入已关闭，无法读取 $promptName（Docker 环境请配置 stdin_open: true 与 tty: true 并通过 docker attach 输入）")

@Suppress("UNCHECKED_CAST")
suspend fun Application.runBotLogin() {
    val bot = dependencies.resolve<Bot<*>>()
    val logger = bot.client.createLogger("Bootstrap")
    when (bot.client.auth) {
        is PcAuthApi -> {
            val pcBot = bot as PcBot
            try {
                pcBot.login(
                    expectedUin = config.protocol.uin.takeIf { it != 0L },
                    onQrCode = { qr -> displayQrCode(qr) },
                    onQrCodeState = { status, scannedUin ->
                        val suffix = scannedUin?.let { " (uin=$it)" }.orEmpty()
                        logger.d { "二维码状态: $status$suffix" }
                    },
                )
            } catch (e: UnexpectedUinException) {
                t.println(
                    TextColors.red(
                        "检测到登录账号 ${e.actualUin} 与配置中指定的 uin ${e.expectedUin} 不匹配，请检查配置或使用正确账号重新扫码。",
                    ),
                )
                throw e
            }
        }

        is AndroidAuthApi -> {
            val androidBot = bot as AndroidBot
            while (true) {
                try {
                    androidBot.login(
                        onRequireCaptchaTicket = { captchaUrl ->
                            val query = captchaUrl.substringAfter("?", "").replace("uin=0", "uin=${config.protocol.uin}")
                            t.println("https://yogurt-captcha.ntqqrev.org/?$query")
                            t.println("请打开网页完成验证码后输入 Ticket，并按 Enter 提交：")
                            readInteractiveLineOrThrow("验证码 Ticket")
                        },
                        onRequireSmsCode = { countryCode, phone, smsUrl ->
                            val target = listOf(countryCode, phone).filter { it.isNotEmpty() }.joinToString("-")
                            t.println("短信已发送到 ${target.ifEmpty { "绑定手机" }}，请输入收到的验证码，并按 Enter 提交。")
                            if (smsUrl.isNotEmpty()) {
                                t.println("若未收到验证码，可打开下方链接完成手动验证后直接按 Enter 继续：")
                                t.println(smsUrl)
                            }
                            readInteractiveLineOrThrow("短信验证码")
                        },
                    )
                    break
                } catch (e: UnstableNetworkException) {
                    t.println("触发 code=237，请打开手动验证链接完成后按 Enter 重试：")
                    t.println(e.manualVerifyUrl)
                    val _ = readInteractiveLineOrThrow("手动验证确认")
                } catch (e: WtLoginException) {
                    t.println(TextColors.red("${e.tag} (code=${e.code})：${e.msg}"))
                    throw e
                }
            }
        }
    }

    if (config.protocol.uin != 0L && bot.client.uin != config.protocol.uin) {
        error("实际登录的 uin ${bot.client.uin} 与配置中的 ${config.protocol.uin} 不匹配")
    }
    logger.i { "登录成功：uin=${bot.client.uin}, uid=${bot.client.uid}" }
}

