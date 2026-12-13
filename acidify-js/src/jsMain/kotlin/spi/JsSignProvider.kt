package org.ntqqrev.acidify.js.spi

import kotlinx.coroutines.await
import kotlinx.coroutines.promise
import org.ntqqrev.acidify.js.JsCoroutineScope
import org.ntqqrev.acidify.spi.LagrangeUrlSignProvider
import org.ntqqrev.acidify.spi.SignProvider
import org.ntqqrev.acidify.spi.SignRequest
import org.ntqqrev.acidify.spi.SignResult
import org.ntqqrev.acidify.spi.linuxCommandWhitelist
import org.ntqqrev.acidify.spi.macAndWinCommandWhitelist
import kotlin.js.Promise

@JsExport
@JsName("SignProvider")
public interface JsSignProvider {
    public fun sign(request: JsSignRequest): Promise<JsSignResult?>
}

@JsExport
@JsName("isSignRequired")
public fun isSignRequired(qua: String, cmd: String): Boolean = when {
    qua.startsWith("V1_LNX_") -> cmd in linuxCommandWhitelist
    qua.startsWith("V1_MAC_") || qua.startsWith("V1_WIN_") -> cmd in macAndWinCommandWhitelist
    else -> true
}

@JsExport
@JsName("LagrangeUrlSignProvider")
public class JsLagrangeUrlSignProvider(
    private val scope: JsCoroutineScope,
    url: String,
    token: String = "",
    fallbackUin: Long = 0L,
) : JsSignProvider {
    internal val delegate: LagrangeUrlSignProvider = LagrangeUrlSignProvider(
        url = url,
        token = token,
        fallbackUin = fallbackUin,
    )

    override fun sign(request: JsSignRequest): Promise<JsSignResult?> = scope.value.promise {
        delegate.sign(
            SignRequest(
                uin = request.uin,
                cmd = request.cmd,
                seq = request.seq,
                payload = request.payload,
                guid = request.guid,
                version = request.version,
                qua = request.qua,
            ),
        )?.let { JsSignResult(it.sign, it.token, it.extra) }
    }
}

internal fun JsSignProvider.asKotlin(): SignProvider =
    if (this is JsLagrangeUrlSignProvider) {
        delegate
    } else {
        SignProvider { request ->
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
    }
