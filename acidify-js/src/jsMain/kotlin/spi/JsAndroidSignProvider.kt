package org.ntqqrev.acidify.js.spi

import kotlinx.coroutines.await
import org.ntqqrev.acidify.spi.AndroidSignProvider
import org.ntqqrev.acidify.spi.SignRequest
import org.ntqqrev.acidify.spi.SignResult
import kotlin.js.JsExport
import kotlin.js.JsName
import kotlin.js.Promise

@JsExport
@JsName("AndroidSignProvider")
public interface JsAndroidSignProvider : JsSignProvider {
    public fun energy(data: String, salt: ByteArray): Promise<ByteArray>
    public fun debugXwid(uin: Long, data: String, guid: ByteArray): Promise<ByteArray>
}

internal fun JsAndroidSignProvider.asKotlin(): AndroidSignProvider = object : AndroidSignProvider {
    override suspend fun sign(request: SignRequest): SignResult? =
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

    override suspend fun energy(data: String, salt: ByteArray): ByteArray =
        this@asKotlin.energy(data, salt).await()

    override suspend fun debugXwid(uin: Long, data: String, guid: ByteArray): ByteArray =
        this@asKotlin.debugXwid(uin, data, guid).await()
}
