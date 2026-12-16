package org.ntqqrev.acidify.milky.api

import io.ktor.server.application.*
import io.ktor.server.plugins.di.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.ntqqrev.acidify.ConnectionState
import org.ntqqrev.acidify.bot.Bot
import org.ntqqrev.milky.ApiGeneralResponse

internal fun Route.apiLoginProtect() {
    val _ = install(createRouteScopedPlugin("ProtectNotLoggedIn") {
        onCall { call ->
            val bot = runCatching {
                this@apiLoginProtect.application.dependencies.resolve<Bot<*>>()
            }.getOrNull()
            if (bot == null || bot.client.connectionState.value !is ConnectionState.Online) {
                call.respond(
                    ApiGeneralResponse(
                        status = "failed",
                        retcode = -403,
                        message = "Bot is not logged in",
                    )
                )
                return@onCall
            }
        }
    })
}

