package org.ntqqrev.yogurt.util

import com.github.ajalt.mordant.rendering.TextColors
import io.ktor.server.application.*
import io.ktor.server.plugins.di.*
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.ntqqrev.acidify.bot.Bot
import org.ntqqrev.acidify.event.ProtocolEvent
import org.ntqqrev.acidify.model.AndroidSessionStore
import org.ntqqrev.acidify.model.PcSessionStore
import org.ntqqrev.ktfs.withFs
import org.ntqqrev.yogurt.Paths
import org.ntqqrev.yogurt.YogurtApp.t

fun loadPcSession(expectedUin: Long): PcSessionStore = withFs {
    if (!Paths.pcSessionStore.exists) return@withFs PcSessionStore.empty()
    restrictFilePermissions(Paths.pcSessionStore)
    val saved = PcSessionStore.fromJson(Paths.pcSessionStore.readText())
    if (expectedUin == 0L || saved.uin == 0L || saved.uin == expectedUin) {
        saved
    } else {
        t.println(TextColors.yellow("现有 SessionStore 的 uin=${saved.uin} 与配置不匹配，正在创建新 SessionStore..."))
        PcSessionStore.empty()
    }
}

fun loadAndroidSession(uin: Long, password: String): AndroidSessionStore = withFs {
    if (!Paths.androidSessionStore.exists) {
        return@withFs AndroidSessionStore.empty(uin, password).also {
            t.println("未找到 Android SessionStore，正在创建新的 SessionStore 并保存到文件...")
            saveSessionJson(Paths.androidSessionStore, it.toJson(includePassword = false))
        }
    }
    restrictFilePermissions(Paths.androidSessionStore)
    val rawText = Paths.androidSessionStore.readText()
    val saved = AndroidSessionStore.fromJson(rawText)
    if (saved.uin == uin) {
        val hadLegacyPasswordOnDisk = runCatching {
            "password" in Json.parseToJsonElement(rawText).jsonObject
        }.getOrDefault(false)
        saved.password = password
        if (hadLegacyPasswordOnDisk) {
            saveSessionJson(Paths.androidSessionStore, saved.toJson(includePassword = false))
        }
        saved
    } else {
        // 不立即覆盖旧文件：uin 配错且登录失败时保留旧账号会话，
        // 登录成功后由 configureSessionStoreAutoSave 覆盖
        t.println(TextColors.yellow("现有 Android SessionStore 与配置不匹配，正在创建新 SessionStore（旧文件保留，登录成功后覆盖）..."))
        AndroidSessionStore.empty(uin, password)
    }
}

fun Application.configureSessionStoreAutoSave() = launch(start = CoroutineStart.UNDISPATCHED) {
    val bot = dependencies.resolve<Bot<*>>()
    val logger = bot.client.createLogger("SessionStore")
    bot.client.events.filterIsInstance<ProtocolEvent.SessionUpdated>().collect { event ->
        when (val session = event.session) {
            is PcSessionStore -> {
                saveSessionJson(Paths.pcSessionStore, session.toJson())
                logger.i { "PC SessionStore 已保存至 ${withFs { Paths.pcSessionStore.absolute }}" }
            }

            is AndroidSessionStore -> {
                saveSessionJson(Paths.androidSessionStore, session.toJson(includePassword = false))
                logger.i { "Android SessionStore 已保存至 ${withFs { Paths.androidSessionStore.absolute }}" }
            }
        }
    }
}

private fun saveSessionJson(path: Path, json: String) = withFs {
    val tmp = Path("$path.tmp")
    tmp.writeText(json)
    restrictFilePermissions(tmp)
    tmp.moveTo(path)
    restrictFilePermissions(path)
}
