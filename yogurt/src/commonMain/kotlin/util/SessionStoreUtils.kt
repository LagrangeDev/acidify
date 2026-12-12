package org.ntqqrev.yogurt.util

import com.github.ajalt.mordant.rendering.TextColors
import io.ktor.server.application.*
import io.ktor.server.plugins.di.*
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch
import org.ntqqrev.acidify.bot.Bot
import org.ntqqrev.acidify.event.ProtocolEvent
import org.ntqqrev.acidify.model.AndroidSessionStore
import org.ntqqrev.acidify.model.PcSessionStore
import org.ntqqrev.ktfs.withFs
import org.ntqqrev.yogurt.Paths
import org.ntqqrev.yogurt.YogurtApp.t

fun loadPcSession(expectedUin: Long): PcSessionStore = withFs {
    if (!Paths.pcSessionStore.exists) return@withFs PcSessionStore.empty()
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
            Paths.androidSessionStore.writeText(it.toJson())
        }
    }
    val saved = AndroidSessionStore.fromJson(Paths.androidSessionStore.readText())
    if (saved.uin == uin && saved.password == password) {
        saved
    } else {
        t.println(TextColors.yellow("现有 Android SessionStore 与配置不匹配，正在创建新 SessionStore..."))
        AndroidSessionStore.empty(uin, password)
    }
}

fun Application.configureSessionStoreAutoSave() = launch(start = CoroutineStart.UNDISPATCHED) {
    val bot = dependencies.resolve<Bot<*>>()
    val logger = bot.client.createLogger("SessionStore")
    bot.client.events.filterIsInstance<ProtocolEvent.SessionUpdated>().collect { event ->
        withFs {
            when (val session = event.session) {
                is PcSessionStore -> {
                    Paths.pcSessionStore.writeText(session.toJson())
                    logger.i { "PC SessionStore 已保存至 ${Paths.pcSessionStore.absolute}" }
                }

                is AndroidSessionStore -> {
                    Paths.androidSessionStore.writeText(session.toJson())
                    logger.i { "Android SessionStore 已保存至 ${Paths.androidSessionStore.absolute}" }
                }
            }
        }
    }
}
