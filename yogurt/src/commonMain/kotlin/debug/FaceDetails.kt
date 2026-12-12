package org.ntqqrev.yogurt.debug

import io.ktor.server.plugins.di.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.ntqqrev.acidify.bot.Bot

fun Route.configureDebugFaceDetailsApi() {
    get("/getFaceDetails") {
        val bot = application.dependencies.resolve<Bot<*>>()
        val faceMap = bot.faceCatalog.getMap(forceUpdate = true)

        call.respond(
            faceMap.entries.sortedWith { a, b ->
                val k1IntOrNull = a.key.toIntOrNull()
                val k2IntOrNull = b.key.toIntOrNull()
                if (k1IntOrNull != null && k2IntOrNull != null) {
                    k1IntOrNull.compareTo(k2IntOrNull)
                } else if (k1IntOrNull == null && k2IntOrNull != null) {
                    1
                } else if (k1IntOrNull != null && k2IntOrNull == null) {
                    -1
                } else {
                    a.key.compareTo(b.key)
                }
            }.associate { it.key to it.value },
        )
    }
}
