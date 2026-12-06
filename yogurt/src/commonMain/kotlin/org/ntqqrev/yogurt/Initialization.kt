package org.ntqqrev.yogurt

import com.github.ajalt.mordant.rendering.TextColors
import io.ktor.server.application.*
import io.ktor.server.plugins.di.*
import kotlinx.coroutines.runBlocking
import org.ntqqrev.acidify.*
import org.ntqqrev.acidify.common.AppInfo
import org.ntqqrev.acidify.common.LagrangeUrlSignProvider
import org.ntqqrev.acidify.common.SessionStore
import org.ntqqrev.acidify.common.android.*
import org.ntqqrev.acidify.exception.UnexpectedUinException
import org.ntqqrev.acidify.exception.UnstableNetworkException
import org.ntqqrev.acidify.exception.WtLoginException
import org.ntqqrev.ktfs.withFs
import org.ntqqrev.yogurt.YogurtApp.config
import org.ntqqrev.yogurt.YogurtApp.t
import org.ntqqrev.yogurt.util.logHandler

fun Application.initializePC(): Bot = withFs {
    require(config.protocol.uin != 0L) {
        "请在配置文件中填写 uin 字段"
    }

    val sessionStore: SessionStore = if (sessionStorePath.exists) {
        SessionStore.fromJson(sessionStorePath.readText()).takeIf {
            it.uin == 0L || it.uin == config.protocol.uin
        } ?: run {
            t.println("找到的 SessionStore 与配置的 uin 不匹配，正在创建新的 SessionStore...")
            SessionStore.empty()
        }
    } else SessionStore.empty()
    val appInfo: AppInfo = when (config.protocol.version) {
        "custom" -> if (customAppInfoPath.exists) {
            AppInfo.fromJson(customAppInfoPath.readText())
        } else {
            throw IllegalStateException("未在 $customAppInfoPath 下找到自定义 AppInfo 文件")
        }

        else -> bundledPCAppInfo["${config.protocol.os}/${config.protocol.version}"]
            ?: throw IllegalStateException("未找到匹配的内置 AppInfo，请检查配置的 OS 和 Version 是否正确")
    }
    val signProvider = LagrangeUrlSignProvider(
        url = config.protocol.signApiUrl,
        token = config.protocol.pcLagrangeSignToken,
        uin = config.protocol.uin,
        guid = sessionStore.guid.toHexString(),
        qua = "V1_${
            when (appInfo.os) {
                "Windows" -> "WIN"
                "Mac" -> "MAC"
                "Linux" -> "LNX"
                else -> throw IllegalStateException()
            }
        }_NQ_${appInfo.currentVersion.replace('-', '_')}_GW_B",
        httpProxy = config.protocol.signApiHttpProxy.ifBlank { null },
    )

    t.println("使用协议 ${appInfo.os} ${appInfo.currentVersion} (AppId: ${appInfo.subAppId})")
    val bot = Bot(
        appInfo = appInfo,
        sessionStore = sessionStore,
        signProvider = signProvider,
        scope = this@initializePC, // application is a CoroutineScope
        minLogLevel = config.logging.coreLogLevel,
        logHandler = YogurtApp.logHandler,
    )
    dependencies {
        provide<AbstractBot> { bot } cleanup { runBlocking { it.offline() } }
    }
    return bot
}

fun Application.initializeAndroid(): AndroidBot = withFs {
    require(config.protocol.uin != 0L && config.protocol.password.isNotEmpty()) {
        "使用 Android 协议登录时，请在配置文件中填写 uin 和 password 字段"
    }
    val sessionStore: AndroidSessionStore = if (androidSessionStorePath.exists) {
        AndroidSessionStore.fromJson(androidSessionStorePath.readText()).takeIf {
            it.uin == config.protocol.uin && it.password == config.protocol.password
        } ?: run {
            t.println("找到的 SessionStore 与配置的 uin 不匹配，正在创建新的 SessionStore...")
            AndroidSessionStore.empty(
                uin = config.protocol.uin,
                password = config.protocol.password
            )
        }
    } else AndroidSessionStore.empty(
        uin = config.protocol.uin,
        password = config.protocol.password
    ).also {
        t.println("未找到 Android SessionStore，正在创建新的 SessionStore 并保存到文件...")
        androidSessionStorePath.writeText(it.toJson())
    }
    val signProvider: AndroidSignProvider = if (!config.protocol.androidUseLegacySign) {
        AndroidUrlSignProvider(
            url = config.protocol.signApiUrl,
            httpProxy = config.protocol.signApiHttpProxy.ifBlank { null },
        )
    } else {
        val (fullVersion, fekitVersion) = bundledAndroidLegacyAppInfo[config.protocol.version]
            ?: throw IllegalStateException(
                "未找到协议版本 ${config.protocol.version} 对应的 fullVersion 和 fekitVersion，请检查配置或联系开发者添加支持"
            )
        AndroidLegacyUrlSignProvider(
            url = config.protocol.signApiUrl,
            fullVersion = fullVersion,
            fekitVersion = fekitVersion,
            androidId = sessionStore.androidId,
            qimei36 = sessionStore.qimei,
            httpProxy = config.protocol.signApiHttpProxy.ifBlank { null },
        )
    }
    val appInfo: AndroidAppInfo = when (config.protocol.version) {
        "fetched" -> throw IllegalStateException("Android 协议不支持通过 Sign API 获取 AppInfo，请使用内置版本或自定义版本")

        "custom" -> if (customAppInfoPath.exists) {
            AndroidAppInfo.fromJson(customAppInfoPath.readText())
        } else {
            throw IllegalStateException("未在 $customAppInfoPath 下找到自定义 AppInfo 文件")
        }

        else -> bundledAndroidAppInfo["${config.protocol.os}/${config.protocol.version}"]
            ?: throw IllegalStateException("未找到匹配的内置 AppInfo，请检查配置的 OS 和 Version 是否正确")
    }
    t.println("使用协议 ${config.protocol.os} ${appInfo.ptVersion} (AppId: ${appInfo.subAppId})")
    val androidBot = AndroidBot(
        appInfo = appInfo,
        sessionStore = sessionStore,
        signProvider = signProvider,
        scope = this@initializeAndroid, // application is a CoroutineScope
        minLogLevel = config.logging.coreLogLevel,
        logHandler = YogurtApp.logHandler,
    )
    dependencies {
        provide<AbstractBot> { androidBot } cleanup { runBlocking { it.offline() } }
    }
    return androidBot
}

suspend fun Application.botLogin() {
    val bot = dependencies.resolve<AbstractBot>()
    when (bot) {
        is Bot -> {
            try {
                bot.login(
                    preloadContacts = config.milky.preloadContacts,
                    expectedUin = config.protocol.uin,
                )
            } catch (e: UnexpectedUinException) {
                t.println(
                    TextColors.red(
                        "检测到登录用户 ${e.actualUin} 与配置文件中指定的 uin ${e.expectedUin} 不匹配，请检查配置文件或使用正确账号重新登录。"
                    )
                )
                throw e
            }
        }

        is AndroidBot -> {
            fun onRequireCaptchaTicket(captchaUrl: String): String {
                val queryParams = captchaUrl.split("?")[1].replace("uin=0", "uin=${bot.uin}")
                t.println("https://yogurt-captcha.ntqqrev.org/?$queryParams")
                t.println("请打开网页完成验证码后输入 Ticket，并按 Enter 提交：")
                return readln().trim()
            }

            fun onRequireSmsCode(countryCode: String, phone: String, url: String): String {
                t.println("短信已发送到 $countryCode-$phone，请输入收到的验证码，并按 Enter 提交。")
                t.println("如果未收到验证码，也可以进行通过下面的 URL 进行手动验证，然后直接按 Enter 以继续登录。")
                t.println(url)
                return readln().trim()
            }

            try {
                bot.login(
                    ::onRequireCaptchaTicket,
                    ::onRequireSmsCode,
                    preloadContacts = config.milky.preloadContacts,
                )
            } catch (e: UnstableNetworkException) {
                t.println("发生 code=237 错误，可能是 Ticket 验证失败或网络环境不稳定，请更换网络环境后重试登录；")
                t.println("或通过下面的 URL 进行手动验证，验证完毕后按 Enter 重新登录。")
                t.println(e.manualVerifyUrl)
                readln()
                botLogin()
            } catch (e: WtLoginException) {
                t.println(TextColors.red("${e.tag} (code=${e.code})：${e.msg}"))
                throw e
            }
        }
    }

    if (bot.uin != config.protocol.uin) {
        throw IllegalStateException(
            "实际登录的 uin ${bot.uin} 与配置文件中指定的 uin ${config.protocol.uin} 不匹配，请检查配置文件或重新登录。"
        )
    }
}