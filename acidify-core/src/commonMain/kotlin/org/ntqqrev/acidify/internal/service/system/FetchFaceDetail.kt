package org.ntqqrev.acidify.internal.service.system

import org.ntqqrev.acidify.internal.AbstractClient
import org.ntqqrev.acidify.internal.proto.oidb.FetchFaceDetailReq
import org.ntqqrev.acidify.internal.proto.oidb.FetchFaceDetailResp
import org.ntqqrev.acidify.internal.service.OidbService
import org.ntqqrev.acidify.internal.service.system.FetchFaceDetails.toBotFaceEntry
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.struct.BotFaceDetail

internal object FetchFaceDetail : OidbService<String, BotFaceDetail?>(0x9155, 1) {
    override fun buildOidb(client: AbstractClient, payload: String): ByteArray = FetchFaceDetailReq(
        emojiId = payload,
        emojiInfo = FetchFaceDetailReq.EmojiInfo(
            idType = 0, // EMOJI_ID_TYPE
            emojiId = payload,
            qzoneCode = "",
        ),
    ).pbEncode()

    override fun parseOidb(client: AbstractClient, payload: ByteArray): BotFaceDetail? {
        val resp = payload.pbDecode<FetchFaceDetailResp>()
        return resp.emoji?.takeIf { it.qSid.isNotEmpty() }?.toBotFaceEntry()
    }
}
