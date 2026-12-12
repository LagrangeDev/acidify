package org.ntqqrev.acidify.js.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.AndroidClient
import kotlin.js.JsExport
import kotlin.js.JsName
import kotlin.js.Promise

@JsExport
@JsName("AndroidAuthApi")
public class JsAndroidAuthApi internal constructor(
    private val androidClient: AndroidClient,
    scope: CoroutineScope,
) : JsAuthApi(androidClient, scope) {
    public fun startPasswordLogin(): Promise<String> = scope.promise {
        androidClient.auth.startPasswordLogin().toString()
    }

    public fun submitCaptcha(ticket: String): Promise<String> = scope.promise {
        androidClient.auth.submitCaptcha(ticket).toString()
    }

    public fun requestSmsCode(): Promise<String> = scope.promise {
        androidClient.auth.requestSmsCode().toString()
    }

    public fun submitSmsCode(smsCode: String): Promise<String> = scope.promise {
        androidClient.auth.submitSmsCode(smsCode).toString()
    }
}
