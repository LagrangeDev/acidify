package org.ntqqrev.acidify.js.spi

import kotlinx.coroutines.await
import org.ntqqrev.acidify.spi.SignProvider
import org.ntqqrev.acidify.spi.SignResult
import kotlin.js.JsExport
import kotlin.js.JsName
import kotlin.js.Promise

@JsExport
@JsName("SignProvider")
public interface JsSignProvider {
    public fun sign(request: JsSignRequest): Promise<JsSignResult?>
}

internal fun JsSignProvider.asKotlin(): SignProvider = SignProvider { request ->
    this@asKotlin.sign(
        JsSignRequest(
            uin = request.uin,
            cmd = request.cmd,
            seq = request.seq,
            payload = request.payload,
            guid = request.guid,
            version = request.version,
            qua = request.qua,
        ),
    ).await()?.let {
        SignResult(it.sign, it.token, it.extra)
    }
}
