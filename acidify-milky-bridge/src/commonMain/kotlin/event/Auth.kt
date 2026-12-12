package org.ntqqrev.acidify.milky.event

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.ntqqrev.acidify.milky.MilkyContext

context(ctx: MilkyContext)
internal fun Route.eventAuth() {
    val _ = install(createRouteScopedPlugin("EventAuth") {
        onCall { call ->
            val logger = ctx.bot.client.createLogger("EventAuthPlugin")
            if (
                call.request.headers["Authorization"] != "Bearer ${ctx.httpAccessToken}" &&
                call.request.queryParameters["access_token"] != ctx.httpAccessToken
            ) {
                logger.i { "${call.request.local.remoteAddress} 未携带正确的 access token，拒绝访问" }
                call.respond(HttpStatusCode.Unauthorized)
                return@onCall
            }
        }
    })
}
