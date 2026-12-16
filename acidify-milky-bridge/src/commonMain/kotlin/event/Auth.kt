package org.ntqqrev.acidify.milky.event

import io.ktor.server.routing.*
import org.ntqqrev.acidify.milky.MilkyContext
import org.ntqqrev.acidify.milky.configureHttpAuth

context(ctx: MilkyContext)
internal fun Route.eventAuth() {
    configureHttpAuth(allowQueryToken = ctx.allowEventQueryToken)
}

