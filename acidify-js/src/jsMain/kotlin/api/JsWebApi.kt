package org.ntqqrev.acidify.js.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.js.model.JsCookieEntry
import kotlin.js.Promise

@JsExport
@JsName("WebApi")
public class JsWebApi internal constructor(
    private val client: AcidifyClient<*>,
    private val scope: CoroutineScope,
) {
    public fun getClientKey(): Promise<String> = scope.promise {
        client.web.getClientKey()
    }

    public fun getSKey(): Promise<String> = scope.promise {
        client.web.getSKey()
    }

    public fun getPSKey(domain: String): Promise<String> = scope.promise {
        client.web.getPSKey(domain)
    }

    public fun getCookies(domain: String): Promise<Array<JsCookieEntry>> = scope.promise {
        client.web.getCookies(domain).entries.map { (name, value) ->
            JsCookieEntry(name = name, value = value)
        }.toTypedArray()
    }

    public fun getCsrfToken(domain: String? = null): Promise<Int> = scope.promise {
        if (domain == null) {
            client.web.getCsrfToken()
        } else {
            client.web.getCsrfToken(domain)
        }
    }
}
