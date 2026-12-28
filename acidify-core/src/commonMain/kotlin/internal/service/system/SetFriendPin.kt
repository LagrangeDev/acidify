package org.ntqqrev.acidify.internal.service.system

import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import org.ntqqrev.acidify.internal.proto.oidb.SetFriendPinReq
import org.ntqqrev.acidify.internal.proto.oidb.SnsUpdateItem
import org.ntqqrev.acidify.internal.service.NoOutputOidbService
import org.ntqqrev.acidify.internal.service.ServiceContext
import org.ntqqrev.acidify.internal.util.pbEncode
import kotlin.time.Clock

internal object SetFriendPin : NoOutputOidbService<SetFriendPin.Req>(0x5d6, 18) {
    class Req(
        val friendUid: String,
        val isPinned: Boolean,
    )

    override fun buildOidb(ctx: ServiceContext, payload: Req): ByteArray = SetFriendPinReq(
        seq = 0,
        domain = 1,
        info = listOf(
            SetFriendPinReq.SnsUpdateBuffer(
                friendUid = payload.friendUid,
                updateItems = listOf(
                    SnsUpdateItem(
                        updateSnsType = 13578,
                        value = if (payload.isPinned) {
                            Buffer().apply { writeInt(Clock.System.now().epochSeconds.toInt()) }.readByteArray()
                        } else {
                            byteArrayOf()
                        },
                    ),
                ),
            ),
        ),
    ).pbEncode()
}
