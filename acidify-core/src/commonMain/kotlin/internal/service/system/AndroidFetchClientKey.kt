package org.ntqqrev.acidify.internal.service.system

import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import org.ntqqrev.acidify.internal.proto.oidb.AndroidFetchClientKeyReq
import org.ntqqrev.acidify.internal.proto.oidb.AndroidFetchClientKeyResp
import org.ntqqrev.acidify.internal.service.NoInputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.model.AndroidAppInfo
import org.ntqqrev.acidify.model.AndroidSessionStore

internal object AndroidFetchClientKey : NoInputOidbService<String>(0x9a2, 12, useReserved = true) {
    private val protobufModule = ProtoBuf {
        encodeDefaults = true
    }

    override fun buildOidb(ctx: ServiceContext, payload: Unit): ByteArray {
        val appInfo = requireNotNull(ctx.appInfo as? AndroidAppInfo) {
            "AndroidFetchClientKey is only supported for Android/Harmony protocol"
        }
        val session = requireNotNull(ctx.session as? AndroidSessionStore) {
            "AndroidFetchClientKey is only supported for Android/Harmony protocol"
        }
        return protobufModule.encodeToByteArray(
            AndroidFetchClientKeyReq(
                appId = appInfo.appId,
                guid = session.guid.toHexString(),
                subAppId = appInfo.subAppId,
            ),
        )
    }

    override fun parseOidb(ctx: ServiceContext, payload: ByteArray): String =
        payload.pbDecode<AndroidFetchClientKeyResp>().clientKey.toHexString()
}
