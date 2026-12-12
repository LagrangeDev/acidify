package org.ntqqrev.acidify.js.spi

import kotlinx.coroutines.await
import org.ntqqrev.acidify.spi.IdentityResolver
import kotlin.js.JsExport
import kotlin.js.JsName
import kotlin.js.Promise

@JsExport
@JsName("IdentityResolver")
public interface JsIdentityResolver {
    public fun resolveUid(uin: Long, groupHint: Long? = null): Promise<String?>
    public fun resolveUin(uid: String): Promise<Long?>
    public fun record(uin: Long, uid: String): Promise<Unit>
}

internal fun JsIdentityResolver.asKotlin(): IdentityResolver = object : IdentityResolver {
    override suspend fun resolveUid(uin: Long, groupHint: Long?): String? =
        this@asKotlin.resolveUid(uin, groupHint).await()

    override suspend fun resolveUin(uid: String): Long? =
        this@asKotlin.resolveUin(uid).await()

    override suspend fun record(uin: Long, uid: String) {
        this@asKotlin.record(uin, uid).await()
    }
}
