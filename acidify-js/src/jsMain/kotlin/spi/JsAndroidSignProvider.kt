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
    public fun energy(
        uin: Long,
        data: String,
        guid: String,
        ver: String,
        version: String,
        qua: String,
    ): Promise<ByteArray>

    public fun debugXwid(
        uin: Long,
        data: String,
        guid: String,
        version: String,
        qua: String,
    ): Promise<ByteArray>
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

    override suspend fun energy(
        uin: Long,
        data: String,
        guid: String,
        ver: String,
        version: String,
        qua: String,
    ): ByteArray = this@asKotlin.energy(uin, data, guid, ver, version, qua).await()

    override suspend fun debugXwid(
        uin: Long,
        data: String,
        guid: String,
        version: String,
        qua: String,
    ): ByteArray = this@asKotlin.debugXwid(uin, data, guid, version, qua).await()
}
