package org.ntqqrev.acidify.internal.service.group

import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import org.ntqqrev.acidify.internal.proto.oidb.SetGroupWholeMuteReq
import org.ntqqrev.acidify.internal.service.NoOutputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext

internal object SetGroupWholeMute : NoOutputOidbService<SetGroupWholeMute.Req>(0x89a, 0) {
    class Req(
        val groupUin: Long,
        val isMute: Boolean,
    )

    private val protobufModule = ProtoBuf {
        encodeDefaults = true
    }

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray = protobufModule.encodeToByteArray(
        SetGroupWholeMuteReq(
            groupCode = payload.groupUin,
            state = SetGroupWholeMuteReq.GroupInfo(
                isMute = if (payload.isMute) -1 else 0,
            ),
        ),
    )
}
