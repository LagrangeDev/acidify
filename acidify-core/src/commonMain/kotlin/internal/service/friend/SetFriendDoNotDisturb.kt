package org.ntqqrev.acidify.internal.service.friend

import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import org.ntqqrev.acidify.internal.proto.oidb.SetFriendDoNotDisturbReq
import org.ntqqrev.acidify.internal.proto.oidb.SnsUpdateItem
import org.ntqqrev.acidify.internal.service.NoOutputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbEncode
import kotlin.time.Clock

internal object SetFriendDoNotDisturb : NoOutputOidbService<SetFriendDoNotDisturb.Req>(0x5d6, 19) {
    class Req(
        val friendUid: String,
        val isDoNotDisturb: Boolean,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray = SetFriendDoNotDisturbReq(
        seq = 0,
        info = listOf(
            SetFriendDoNotDisturbReq.SnsUpdateBuffer(
                friendUid = payload.friendUid,
                updateItems = listOf(
                    SnsUpdateItem(
                        updateSnsType = 13579,
                        value = if (payload.isDoNotDisturb) {
                            Buffer().apply {
                                writeInt(Clock.System.now().epochSeconds.toInt())
                                writeInt(-1)
                            }.readByteArray()
                        } else {
                            null
                        },
                    ),
                ),
            ),
        ),
        domain = 1,
    ).pbEncode()
}
